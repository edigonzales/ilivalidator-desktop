package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliReference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Wraps an iox-ili {@link IomObject} to provide the typed {@link IliObject} API
 * for use in Groovy rule closures.
 *
 * <p>This is the production implementation backed by the real iox-ili object
 * model. Each wrapped {@code IomObject} retains its original TID and tag.
 *
 * <h3>Null and error semantics</h3>
 * <ul>
 *   <li>If an attribute is not defined, convenience methods return {@code null}</li>
 *   <li>If an attribute value cannot be parsed (e.g. non-numeric string for {@code number()}),
 *       an {@link IllegalArgumentException} is thrown with the attribute name
 *       and object TID for diagnosis</li>
 * </ul>
 *
 * <h3>Thread safety</h3>
 * Instances are immutable after construction. Method calls are read-only
 * accesses to the underlying IomObject.
 */
public final class IomObjectIliWrapper implements IliObject {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final IomObject delegate;

    /**
     * Creates a wrapper around an IomObject.
     *
     * @param delegate the iox-ili object to wrap (must not be null)
     * @throws IllegalArgumentException if delegate is null
     */
    public IomObjectIliWrapper(IomObject delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate must not be null");
        }
        this.delegate = delegate;
    }

    @Override
    public String tid() {
        return delegate.getobjectoid();
    }

    @Override
    public String objectTag() {
        return delegate.getobjecttag();
    }

    @Override
    public boolean isDefined(String attribute) {
        return delegate.getattrvaluecount(attribute) > 0;
    }

    @Override
    public int valueCount(String attribute) {
        return delegate.getattrvaluecount(attribute);
    }

    @Override
    public String text(String attribute) {
        if (!isDefined(attribute)) {
            return null;
        }
        return delegate.getattrvalue(attribute);
    }

    @Override
    public Optional<String> optionalText(String attribute) {
        return Optional.ofNullable(text(attribute));
    }

    @Override
    public BigDecimal number(String attribute) {
        String raw = text(attribute);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Attribute '" + attribute + "' is not a valid number: '" + raw + "' on object " + tid(), e);
        }
    }

    @Override
    public Optional<BigDecimal> optionalNumber(String attribute) {
        return Optional.ofNullable(number(attribute));
    }

    @Override
    public Boolean bool(String attribute) {
        String raw = text(attribute);
        if (raw == null) {
            return null;
        }
        if ("true".equalsIgnoreCase(raw)) {
            return true;
        }
        if ("false".equalsIgnoreCase(raw)) {
            return false;
        }
        throw new IllegalArgumentException(
            "Attribute '" + attribute + "' is not a valid boolean: '" + raw + "' on object " + tid());
    }

    @Override
    public String enumValue(String attribute) {
        return text(attribute);
    }

    @Override
    public LocalDate date(String attribute) {
        String raw = text(attribute);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                "Attribute '" + attribute + "' is not a valid date: '" + raw + "' on object " + tid(), e);
        }
    }

    @Override
    public LocalDateTime dateTime(String attribute) {
        String raw = text(attribute);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw, DATE_TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                "Attribute '" + attribute + "' is not a valid dateTime: '" + raw + "' on object " + tid(), e);
        }
    }

    @Override
    public IliObject struct(String attribute) {
        if (!isDefined(attribute)) {
            return null;
        }
        IomObject child = delegate.getattrobj(attribute, 0);
        if (child == null) {
            return null;
        }
        return new IomObjectIliWrapper(child);
    }

    @Override
    public List<IliObject> structures(String attribute) {
        int count = valueCount(attribute);
        List<IliObject> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            IomObject child = delegate.getattrobj(attribute, i);
            if (child != null) {
                result.add(new IomObjectIliWrapper(child));
            } else {
                result.add(null);
            }
        }
        return result;
    }

    @Override
    public IliReference reference(String roleOrAttribute) {
        return IomObjectIliReference.from(delegate, roleOrAttribute);
    }

    @Override
    public Object raw(String attribute) {
        return text(attribute);
    }

    @Override
    public IomObject unwrap() {
        return delegate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IomObjectIliWrapper that)) return false;
        return delegate.equals(that.delegate);
    }

    @Override
    public int hashCode() {
        return delegate.hashCode();
    }

    @Override
    public String toString() {
        return "IliObject{tag=" + objectTag() + ", tid=" + tid() + "}";
    }

    /**
     * Extracts reference information from an IomObject's REF attribute.
     */
    private static final class IomObjectIliReference implements IliReference {

        private final String targetOid;
        private final String targetBasketOid;

        IomObjectIliReference(String targetOid, String targetBasketOid) {
            this.targetOid = targetOid;
            this.targetBasketOid = targetBasketOid;
        }

        static IliReference from(IomObject delegate, String roleOrAttribute) {
            if (!delegate.getobjecttag().equals("REF") && !delegate.getobjecttag().equals(roleOrAttribute)) {
                IomObject child = delegate.getattrobj(roleOrAttribute, 0);
                if (child != null) {
                    return from(child, null);
                }
            }
            return new IomObjectIliReference(delegate.getobjectrefoid(), delegate.getobjectrefbid());
        }

        @Override
        public String targetOid() {
            return targetOid;
        }

        @Override
        public String targetBasketOid() {
            return targetBasketOid;
        }

        @Override
        public boolean isExternal() {
            return targetBasketOid != null && !targetBasketOid.isEmpty();
        }

        @Override
        public String toString() {
            return "IliReference{oid=" + targetOid + ", basket=" + targetBasketOid + "}";
        }
    }
}
