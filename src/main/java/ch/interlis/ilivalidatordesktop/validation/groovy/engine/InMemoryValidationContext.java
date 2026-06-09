package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.ValidationContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * An in-memory {@link ValidationContext} for testing without ilivalidator.
 *
 * <p>Objects are added programmatically via {@link #addObject(String, IliObject)}
 * or {@link #addObjects(String, List)}. This implementation performs linear
 * scans for existence and uniqueness checks (no attribute index is built),
 * making it suitable for small test data sets.
 *
 * <p>For production use with large data sets, use {@link PooledValidationContext}
 * which builds an attribute index for efficient unique/exists lookups.
 */
public class InMemoryValidationContext implements ValidationContext {

    private final Map<String, List<IliObject>> objectsByClass = new LinkedHashMap<>();
    private final Map<String, IliObject> objectsByTid = new LinkedHashMap<>();
    private final Map<String, Object> parameters = new LinkedHashMap<>();

    public InMemoryValidationContext() {
    }

    /**
     * Adds a single object to this context.
     *
     * @param scopedClassName the INTERLIS class name
     * @param object          the wrapped object
     */
    public void addObject(String scopedClassName, IliObject object) {
        objectsByClass.computeIfAbsent(scopedClassName, k -> new ArrayList<>()).add(object);
        if (object.tid() != null) {
            objectsByTid.put(object.tid(), object);
        }
    }

    /**
     * Adds multiple objects of the same class to this context.
     *
     * @param scopedClassName the INTERLIS class name
     * @param objects         the list of wrapped objects
     */
    public void addObjects(String scopedClassName, List<IliObject> objects) {
        for (IliObject obj : objects) {
            addObject(scopedClassName, obj);
        }
    }

    /**
     * Sets a named parameter for rule evaluation.
     */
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

    @Override
    public boolean unique(Collection<String> scopedClassNames, String attributeName, Object value) {
        if (value == null) {
            return true;
        }
        Set<String> classSet = scopedClassNames instanceof Set
            ? (Set<String>) scopedClassNames
            : Set.copyOf(scopedClassNames);

        long count = 0;
        for (String className : classSet) {
            List<IliObject> list = objectsByClass.get(className);
            if (list == null) {
                continue;
            }
            for (IliObject obj : list) {
                Object attrValue = obj.raw(attributeName);
                if (value.equals(attrValue)) {
                    count++;
                    if (count > 1) {
                        return false;
                    }
                }
            }
        }
        return count <= 1;
    }

    @Override
    public List<IliObject> findAll(String scopedClassName, Predicate<IliObject> predicate) {
        List<IliObject> list = objectsByClass.get(scopedClassName);
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().filter(predicate).collect(Collectors.toUnmodifiableList());
    }
}
