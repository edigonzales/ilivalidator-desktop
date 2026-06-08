package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import java.util.Collections;
import java.util.List;

public record TargetClass(String scopedName) {

    public TargetClass {
        if (scopedName == null || scopedName.isBlank()) {
            throw new IllegalArgumentException("scopedName must not be null or blank");
        }
    }

    public static TargetClass of(String name) {
        return new TargetClass(name);
    }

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
