package ch.interlis.ilivalidatordesktop.validation.groovy.api;

/**
 * Represents an INTERLIS reference (association or external reference) of an object.
 *
 * <p>Obtained via {@link IliObject#reference(String)}.
 * Provides access to the target object's OID, basket OID, and whether the
 * reference points to an external object.
 */
public interface IliReference {

    /**
     * The target object's OID.
     *
     * @return the OID string, never null
     */
    String targetOid();

    /**
     * The target object's basket OID.
     *
     * @return the basket OID, or {@code null} for internal references
     */
    String targetBasketOid();

    /**
     * Whether the reference points to an object in a different basket (external reference).
     *
     * <p>A reference is external if {@link #targetBasketOid()} is non-null and non-empty.
     *
     * @return {@code true} if the referenced object lives in another basket
     */
    boolean isExternal();
}
