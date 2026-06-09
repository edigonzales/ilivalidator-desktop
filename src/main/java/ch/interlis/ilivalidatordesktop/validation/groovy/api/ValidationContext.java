package ch.interlis.ilivalidatordesktop.validation.groovy.api;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Controlled, safe API for cross-object queries during rule evaluation.
 *
 * <p>Provides methods to search, count, and check existence of other objects
 * in the data pool. This is the second parameter of {@code check} and {@code where}
 * closures:
 *
 * <pre>{@code
 * check { self, ctx ->
 *     ctx.exists('Reference.Topic.Municipality', 'id', self.text('municipalityId'))
 * }
 *
 * check { self, ctx ->
 *     ctx.unique(['Catalog.Topic.Dataset'], 'identifier', self.text('identifier'))
 * }
 * }</pre>
 *
 * <h3>Lifecycle</h3>
 * A {@code ValidationContext} belongs to exactly one validation run.
 * It must not be used after the run completes. The context is closed automatically
 * by the engine; do not hold references to it.
 *
 * <h3>Performance</h3>
 * The production implementation ({@code PooledValidationContext}) builds internal
 * indices on first access to enable efficient uniqueness and existence checks
 * without O(n^2) scans. The {@link #unique(Collection, String, Object)} method
 * uses an attribute index with O(1) lookup.
 *
 * @see IliObject
 */
public interface ValidationContext {

    /**
     * Returns all objects of the given INTERLIS class.
     *
     * @param scopedClassName the fully qualified class name, e.g. {@code "Catalog.Topic.Dataset"}
     * @return an iterable over all matching objects; empty if none found
     */
    Iterable<IliObject> objects(String scopedClassName);

    /**
     * Returns the total number of objects of the given class.
     *
     * @param scopedClassName the fully qualified class name
     * @return the object count, or 0 if the class has no objects
     */
    long count(String scopedClassName);

    /**
     * Returns the number of objects of the given class matching the predicate.
     *
     * @param scopedClassName the fully qualified class name
     * @param predicate       filter to apply to each object
     * @return the count of matching objects
     */
    long count(String scopedClassName, Predicate<IliObject> predicate);

    /**
     * Checks whether at least one object of the given class matches the predicate.
     *
     * @param scopedClassName the fully qualified class name
     * @param predicate       filter to apply to each object
     * @return {@code true} if a matching object exists
     */
    boolean exists(String scopedClassName, Predicate<IliObject> predicate);

    /**
     * Convenience: checks whether any object of the given class has the specified
     * attribute value.
     *
     * <p>Example: verify a referenced municipality exists:
     * <pre>{@code
     * ctx.exists('Reference.Topic.Municipality', 'identifier', self.text('municipalityId'))
     * }</pre>
     *
     * @param scopedClassName the fully qualified class name
     * @param attributeName   the attribute to compare
     * @param expectedValue   the expected value ({@code null} matches undefined attributes)
     * @return {@code true} if a matching object exists
     */
    boolean exists(String scopedClassName, String attributeName, Object expectedValue);

    /**
     * Finds an object by its technical identifier (TID).
     *
     * @param tid the object's TID
     * @return the object wrapped in Optional, or {@link Optional#empty()} if not found
     */
    Optional<IliObject> findByTid(String tid);

    /**
     * Returns a named parameter value.
     *
     * <p>Parameters are defined at the top level of a rule file using the
     * {@code parameter} DSL function.
     *
     * @param name the parameter name
     * @return the parameter value, or {@code null} if not set
     */
    Object parameter(String name);

    /**
     * Checks that the given attribute value is unique across the specified classes.
     *
     * <p>Returns {@code true} if the value appears at most once in the union
     * of objects from all specified classes. Returns {@code true} immediately
     * if {@code value} is {@code null} (null values are considered unique).
     *
     * <p>Example: ensure no two resources share the same identifier:
     * <pre>{@code
     * def resources = ['Catalog.Topic.Dataset', 'Catalog.Topic.DatasetSeries']
     * check { self, ctx ->
     *     ctx.unique(resources, 'identifier', self.text('identifier'))
     * }
     * }</pre>
     *
     * <p>Uses an internal attribute index for efficient lookup.
     *
     * @param scopedClassNames the classes to search across
     * @param attributeName    the attribute to compare
     * @param value            the value to check for uniqueness ({@code null} = always unique)
     * @return {@code true} if the value is unique (appears at most once)
     */
    boolean unique(Collection<String> scopedClassNames, String attributeName, Object value);

    /**
     * Finds all objects of the given class matching the predicate.
     *
     * @param scopedClassName the fully qualified class name
     * @param predicate       filter to apply to each object
     * @return an unmodifiable list of matching objects; empty list if none found
     */
    List<IliObject> findAll(String scopedClassName, Predicate<IliObject> predicate);

    /**
     * Returns engine-level metrics for the current validation run.
     *
     * <p>Includes: total objects indexed, number of indexed classes,
     * context build time, query count, index lookup count, and per-rule invocation counts.
     *
     * <p>The default implementation returns an empty map.
     *
     * @return a map of metric names to values
     */
    default Map<String, Object> metrics() {
        return Collections.emptyMap();
    }
}
