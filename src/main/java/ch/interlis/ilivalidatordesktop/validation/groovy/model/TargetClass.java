package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import java.util.Collections;
import java.util.List;

/**
 * An INTERLIS class that a rule targets.
 *
 * <p>A target class is identified by its scoped INTERLIS name,
 * e.g. {@code Catalog.Topic.Dataset}.
 *
 * <p>A single rule can apply to multiple target classes.
 */
public record TargetClass(String scopedName) {

    /**
     * Creates a target class reference.
     *
     * @param scopedName the fully qualified INTERLIS class name
     * @throws IllegalArgumentException if {@code scopedName} is null or blank
     */
    public TargetClass {
        if (scopedName == null || scopedName.isBlank()) {
            throw new IllegalArgumentException("scopedName must not be null or blank");
        }
    }

    /**
     * Creates a TargetClass from a scoped name. Convenience factory.
     */
    public static TargetClass of(String name) {
        return new TargetClass(name);
    }

    /**
     * Creates an unmodifiable list of TargetClass instances from variable-argument names.
     */
    public static List<TargetClass> ofAll(String... names) {
        List<TargetClass> list = new java.util.ArrayList<>();
        for (String name : names) {
            list.add(new TargetClass(name));
        }
        return Collections.unmodifiableList(list);
    }

    @Override
    public String toString() {
        return scopedName;
    }
}
