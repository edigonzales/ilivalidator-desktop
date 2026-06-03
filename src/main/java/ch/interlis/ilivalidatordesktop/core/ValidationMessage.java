package ch.interlis.ilivalidatordesktop.core;

/**
 * Structured validation message.
 *
 * @param severity      message severity
 * @param message       original log message text
 * @param dataSource    source file / dataset, if known
 * @param objectOrLine  object ID or line number, if known
 * @param modelElement  affected model element, if known
 */
public record ValidationMessage(
    Severity severity,
    String message,
    String dataSource,
    String objectOrLine,
    String modelElement
) {}
