package ch.interlis.ilivalidatordesktop.core;

import ch.ehi.basics.logging.EhiLogger;
import ch.ehi.basics.logging.LogEvent;
import ch.ehi.basics.logging.LogListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Captures EhiLogger output during a validation run.
 *
 * <p>Collects raw log text and attempts to create structured
 * {@link ValidationMessage} objects from log events.</p>
 */
public class LogCaptureListener implements LogListener {

    private final StringBuilder rawLogBuilder = new StringBuilder();
    private final List<ValidationMessage> messages = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void logEvent(LogEvent event) {
        String text = event.getEventMsg();
        if (text == null) return;

        rawLogBuilder.append(text).append("\n");

        Severity severity = mapSeverity(event);
        messages.add(new ValidationMessage(
            severity,
            text,
            "", // dataSource unknown at this level
            "", // objectOrLine unknown
            ""  // modelElement unknown
        ));
    }

    private Severity mapSeverity(LogEvent event) {
        int kind = event.getEventKind();
        switch (kind) {
            case LogEvent.ERROR:
                return Severity.ERROR;
            case LogEvent.UNUSUAL_STATE_TRACE:
                return Severity.WARNING;
            case LogEvent.STATE_TRACE:
            case LogEvent.DEBUG_TRACE:
                return Severity.TRACE;
            case LogEvent.ADAPTION:
            case LogEvent.STATE:
            default:
                return Severity.INFO;
        }
    }

    public String getRawLog() {
        return rawLogBuilder.toString();
    }

    public List<ValidationMessage> getMessages() {
        return new ArrayList<>(messages);
    }

    public void clear() {
        rawLogBuilder.setLength(0);
        messages.clear();
    }

    public void register() {
        EhiLogger.getInstance().addListener(this);
    }

    public void unregister() {
        EhiLogger.getInstance().removeListener(this);
    }
}
