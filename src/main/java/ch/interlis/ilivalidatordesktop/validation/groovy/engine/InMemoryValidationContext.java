package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.ValidationContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class InMemoryValidationContext implements ValidationContext {

    private final Map<String, List<IliObject>> objectsByClass = new LinkedHashMap<>();
    private final Map<String, IliObject> objectsByTid = new LinkedHashMap<>();
    private final Map<String, Object> parameters = new LinkedHashMap<>();

    public InMemoryValidationContext() {
    }

    public void addObject(String scopedClassName, IliObject object) {
        objectsByClass.computeIfAbsent(scopedClassName, k -> new ArrayList<>()).add(object);
        if (object.tid() != null) {
            objectsByTid.put(object.tid(), object);
        }
    }

    public void addObjects(String scopedClassName, List<IliObject> objects) {
        for (IliObject obj : objects) {
            addObject(scopedClassName, obj);
        }
    }

    public void setParameter(String name, Object value) {
        parameters.put(name, value);
    }

    @Override
    public Iterable<IliObject> objects(String scopedClassName) {
        return objectsByClass.getOrDefault(scopedClassName, Collections.emptyList());
    }

    @Override
    public long count(String scopedClassName) {
        List<IliObject> list = objectsByClass.get(scopedClassName);
        return list == null ? 0 : list.size();
    }

    @Override
    public long count(String scopedClassName, Predicate<IliObject> predicate) {
        List<IliObject> list = objectsByClass.get(scopedClassName);
        if (list == null) {
            return 0;
        }
        return list.stream().filter(predicate).count();
    }

    @Override
    public boolean exists(String scopedClassName, Predicate<IliObject> predicate) {
        List<IliObject> list = objectsByClass.get(scopedClassName);
        if (list == null) {
            return false;
        }
        return list.stream().anyMatch(predicate);
    }

    @Override
    public boolean exists(String scopedClassName, String attributeName, Object expectedValue) {
        return exists(scopedClassName, obj -> {
            Object actual = obj.raw(attributeName);
            if (actual == null) {
                return expectedValue == null;
            }
            return actual.equals(expectedValue);
        });
    }

    @Override
    public Optional<IliObject> findByTid(String tid) {
        return Optional.ofNullable(objectsByTid.get(tid));
    }

    @Override
    public Object parameter(String name) {
        return parameters.get(name);
    }
}
