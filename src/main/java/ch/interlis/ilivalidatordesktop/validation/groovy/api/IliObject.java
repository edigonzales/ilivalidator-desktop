package ch.interlis.ilivalidatordesktop.validation.groovy.api;

import ch.interlis.iom.IomObject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * A wrapped INTERLIS object providing typed, safe access to its attributes.
 *
 * <p>This is the primary API for accessing the current object being validated
 * inside a Groovy {@code check} or {@code where} closure.
 *
 * <h3>Null and undefined values</h3>
 * Convenience methods ({@link #text(String)}, {@link #number(String)}, etc.)
 * return {@code null} when the attribute is not defined on the object.
 * Use {@link #isDefined(String)} to explicitly check if an attribute has a value.
 * Optional variants ({@link #optionalText(String)}, {@link #optionalNumber(String)})
 * return {@link Optional#empty()} for undefined values.
 *
 * <h3>Error handling</h3>
 * Accessing an attribute with the wrong type method (e.g. calling {@code number()}
 * on a text attribute) throws {@link IllegalArgumentException}. The exception
 * message includes the attribute name and object TID for diagnosis.
 *
 * <h3>Usage in Groovy rules</h3>
 * <pre>{@code
 * check { self ->
 *     self.text('title') != null
 * }
 *
 * check { self, ctx ->
 *     self.number('minimum') <= self.number('maximum')
 * }
 * }</pre>
 */
public interface IliObject {

    /**
     * The technical identifier (TID) of this object.
     *
     * @return the object's TID, never null
     */
    String tid();

    /**
     * The INTERLIS object tag (class name without model qualification).
     *
     * @return the object tag, e.g. {@code "Dataset"}, never null
     */
    String objectTag();

    /**
     * Checks whether the given attribute has at least one value on this object.
     *
     * @param attribute the attribute name (case-sensitive)
     * @return {@code true} if the attribute has a value
     */
    boolean isDefined(String attribute);

    /**
     * Returns the number of values for the given attribute.
     *
     * @param attribute the attribute name
     * @return 0 if the attribute is not defined
     */
    int valueCount(String attribute);

    // ---- Text ----

    /**
     * Returns the attribute value as String.
     *
     * @param attribute the attribute name
     * @return the value, or {@code null} if the attribute is not defined
     */
    String text(String attribute);

    /**
     * Returns the attribute value as {@link Optional}.
     *
     * @param attribute the attribute name
     * @return the value wrapped in Optional, or {@link Optional#empty()} if undefined
     */
    Optional<String> optionalText(String attribute);

    // ---- Number ----

    /**
     * Returns the attribute value as {@link BigDecimal}.
     *
     * @param attribute the attribute name
     * @return the value, or {@code null} if the attribute is not defined
     * @throws IllegalArgumentException if the value cannot be parsed as a number
     */
    BigDecimal number(String attribute);

    /**
     * Returns the attribute value as {@link Optional Optional&lt;BigDecimal&gt;}.
     *
     * @param attribute the attribute name
     * @return the value wrapped in Optional, or {@link Optional#empty()} if undefined
     * @throws IllegalArgumentException if the value cannot be parsed as a number
     */
    Optional<BigDecimal> optionalNumber(String attribute);

    // ---- Boolean ----

    /**
     * Returns the attribute value as Boolean ({@code true}/{@code false}).
     *
     * @param attribute the attribute name
     * @return the value, or {@code null} if the attribute is not defined
     * @throws IllegalArgumentException if the value is neither "true" nor "false"
     */
    Boolean bool(String attribute);

    // ---- Enum ----

    /**
     * Returns the attribute value as an enum string.
     *
     * <p>Semantically identical to {@link #text(String)}, provided for clarity
     * when accessing INTERLIS enum attributes.
     *
     * @param attribute the attribute name
     * @return the enum value, or {@code null} if the attribute is not defined
     */
    String enumValue(String attribute);

    // ---- Date/DateTime ----

    /**
     * Returns the attribute value as {@link LocalDate} (ISO format).
     *
     * @param attribute the attribute name
     * @return the date, or {@code null} if the attribute is not defined
     * @throws IllegalArgumentException if the value cannot be parsed as a date
     */
    LocalDate date(String attribute);

    /**
     * Returns the attribute value as {@link LocalDateTime} (ISO format).
     *
     * @param attribute the attribute name
     * @return the date-time, or {@code null} if the attribute is not defined
     * @throws IllegalArgumentException if the value cannot be parsed as a date-time
     */
    LocalDateTime dateTime(String attribute);

    // ---- Structures ----

    /**
     * Returns a single embedded structure as {@link IliObject}.
     *
     * @param attribute the attribute name (structure role name)
     * @return the wrapped structure, or {@code null} if not defined
     */
    IliObject struct(String attribute);

    /**
     * Returns a list of embedded structures, each wrapped as {@link IliObject}.
     *
     * @param attribute the attribute name (multi-value structure role name)
     * @return the list of structures; empty list if none defined.
     *     Individual elements may be {@code null} for empty structure slots.
     */
    List<IliObject> structures(String attribute);

    // ---- References ----

    /**
     * Returns an {@link IliReference} for the given role or attribute.
     *
     * @param roleOrAttribute the role name or reference attribute name
     * @return the reference, never null
     */
    IliReference reference(String roleOrAttribute);

    // ---- Raw access ----

    /**
     * Returns the raw attribute value as Object.
     *
     * <p>Currently returns the same as {@link #text(String)}.
     * Intended for future use with structured types.
     *
     * @param attribute the attribute name
     * @return the raw value, or {@code null} if not defined
     */
    Object raw(String attribute);

    /**
     * Unwraps and returns the underlying {@link IomObject}.
     *
     * <p>Use this only if you need direct access to the iox-ili object model.
     * Prefer the typed methods for normal rule logic.
     *
     * @return the raw IomObject
     */
    IomObject unwrap();
}
