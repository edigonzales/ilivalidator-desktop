package ch.interlis.ilivalidatordesktop.validation.groovy.api;

/**
 * A typed reference to an INTERLIS class with a generated wrapper type.
 *
 * <p>Used by the typed model API generator to provide compile-time-safe
 * access to INTERLIS classes in Groovy rules:
 *
 * <pre>{@code
 * import static generated.CatalogModel.*
 *
 * rules {
 *     mandatory('title-present') {
 *         on Dataset  // Dataset implements IliClassRef<DatasetWrapper>
 *
 *         check { DatasetWrapper self ->
 *             self.title != null
 *         }
 *     }
 * }
 * }</pre>
 *
 * <p>This interface is part of the future typed model API (Phase 8).
 * For the initial DSL, use string-based target class names with {@code on 'Model.Topic.Class'}.
 *
 * @param <T> the generated wrapper type implementing {@link IliObject}
 */
public interface IliClassRef<T extends IliObject> {

    /**
     * The fully qualified INTERLIS class name.
     *
     * @return e.g. {@code "Catalog.Topic.Dataset"}
     */
    String scopedName();

    /**
     * The generated wrapper type for this class.
     *
     * @return a class that implements {@link IliObject}
     */
    Class<T> wrapperType();
}
