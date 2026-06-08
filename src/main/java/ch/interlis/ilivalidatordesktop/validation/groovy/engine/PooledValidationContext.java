package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.ValidationContext;
import ch.interlis.iox_j.validator.ObjectPool;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class PooledValidationContext implements ValidationContext, AutoCloseable {

    private final ObjectPool objectPool;
    private final Set<String> targetClasses;
    private final ValidationMetrics metrics = new ValidationMetrics();

    private volatile boolean initialized;
    private final Object initLock = new Object();

    private final Map<String, List<IliObject>> objectsByClass = new LinkedHashMap<>();
    private final Map<String, IliObject> objectsByTid = new LinkedHashMap<>();
    private final Map<String, Map<Object, List<IliObject>>> attributeIndex = new LinkedHashMap<>();
    private final Map<String, Object> parameters = new LinkedHashMap<>();

    public PooledValidationContext(ObjectPool objectPool, Set<String> targetClasses) {
        if (objectPool == null) {
            throw new IllegalArgumentException("objectPool must not be null");
        }
        if (targetClasses == null) {
            throw new IllegalArgumentException("targetClasses must not be null");
        }
        this.objectPool = objectPool;
        this.targetClasses = Collections.unmodifiableSet(targetClasses);
    }

    private void ensureInitialized() {
        if (!initialized) {
            synchronized (initLock) {
                if (!initialized) {
                    buildIndices();
                    initialized = true;
                }
            }
        }
    }

    private void buildIndices() {
        long startNanos = System.nanoTime();
        int totalObjects = 0;

        Set<String> basketIds = objectPool.getDataBids();
        if (basketIds == null) {
            metrics.setTotalObjects(0);
            metrics.setIndexedClasses(0);
            metrics.setContextBuildTimeNanos(System.nanoTime() - startNanos);
            return;
        }

        for (String bid : basketIds) {
            var poolMap = objectPool.getObjectsOfBasketId(bid);
            if (poolMap == null) {
                continue;
            }
            Iterator<?> it = poolMap.valueIterator();
            while (it.hasNext()) {
                Object value = it.next();
                if (!(value instanceof IomObject iomObject)) {
                    continue;
                }
                String tag = iomObject.getobjecttag();
                if (tag == null || !targetClasses.contains(tag)) {
                    continue;
                }
                IliObject iliObj = new IomObjectIliWrapper(iomObject);

                List<IliObject> classList = objectsByClass.computeIfAbsent(tag, k -> new ArrayList<>());
                if (!classList.contains(iliObj)) {
                    classList.add(iliObj);
                } else {
                    continue;
                }

                totalObjects++;
                String tid = iomObject.getobjectoid();
                if (tid != null) {
                    objectsByTid.putIfAbsent(tid, iliObj);
                }

                for (int i = 0; i < iomObject.getattrcount(); i++) {
                    String attrName = iomObject.getattrname(i);
                    Object attrValue = iomObject.getattrvalue(attrName);
                    if (attrValue != null) {
                        List<IliObject> attrList = attributeIndex
                            .computeIfAbsent(attrName, k -> new LinkedHashMap<>())
                            .computeIfAbsent(attrValue, k -> new ArrayList<>());
                        if (!attrList.contains(iliObj)) {
                            attrList.add(iliObj);
                        }
                    }
                }
            }
        }

        metrics.setTotalObjects(totalObjects);
        metrics.setIndexedClasses(objectsByClass.size());
        metrics.setContextBuildTimeNanos(System.nanoTime() - startNanos);
    }

    @Override
    public Iterable<IliObject> objects(String scopedClassName) {
        ensureInitialized();
        return objectsByClass.getOrDefault(scopedClassName, Collections.emptyList());
    }

    @Override
    public long count(String scopedClassName) {
        ensureInitialized();
        List<IliObject> list = objectsByClass.get(scopedClassName);
        metrics.incrementQueryCount();
        metrics.incrementIndexLookupCount();
        return list == null ? 0 : list.size();
    }

    @Override
    public long count(String scopedClassName, Predicate<IliObject> predicate) {
        ensureInitialized();
        List<IliObject> list = objectsByClass.get(scopedClassName);
        metrics.incrementQueryCount();
        if (list == null) {
            return 0;
        }
        return list.stream().filter(predicate).count();
    }

    @Override
    public boolean exists(String scopedClassName, Predicate<IliObject> predicate) {
        ensureInitialized();
        List<IliObject> list = objectsByClass.get(scopedClassName);
        metrics.incrementQueryCount();
        if (list == null) {
            return false;
        }
        return list.stream().anyMatch(predicate);
    }

    @Override
    public boolean exists(String scopedClassName, String attributeName, Object expectedValue) {
        ensureInitialized();
        metrics.incrementQueryCount();

        Map<Object, List<IliObject>> attrMap = attributeIndex.get(attributeName);
        if (attrMap == null) {
            return false;
        }
        List<IliObject> objectsWithValue = attrMap.get(expectedValue);
        if (objectsWithValue == null) {
            return false;
        }
        metrics.incrementIndexLookupCount();
        for (IliObject obj : objectsWithValue) {
            if (scopedClassName.equals(obj.objectTag())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Optional<IliObject> findByTid(String tid) {
        ensureInitialized();
        metrics.incrementQueryCount();
        metrics.incrementIndexLookupCount();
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
        ensureInitialized();
        metrics.incrementQueryCount();

        Map<Object, List<IliObject>> attrMap = attributeIndex.get(attributeName);
        if (attrMap == null) {
            return true;
        }
        List<IliObject> objectsWithValue = attrMap.get(value);
        if (objectsWithValue == null) {
            return true;
        }

        Set<String> classSet = scopedClassNames instanceof Set
            ? (Set<String>) scopedClassNames
            : Set.copyOf(scopedClassNames);

        metrics.incrementIndexLookupCount();

        long count = objectsWithValue.stream()
            .filter(obj -> classSet.contains(obj.objectTag()))
            .count();

        return count <= 1;
    }

    @Override
    public List<IliObject> findAll(String scopedClassName, Predicate<IliObject> predicate) {
        ensureInitialized();
        List<IliObject> list = objectsByClass.get(scopedClassName);
        metrics.incrementQueryCount();
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().filter(predicate).collect(Collectors.toUnmodifiableList());
    }

    @Override
    public Map<String, Object> metrics() {
        return metrics.toMap();
    }

    public int totalObjects() {
        ensureInitialized();
        return metrics.totalObjects();
    }

    public int indexedClasses() {
        ensureInitialized();
        return metrics.indexedClasses();
    }

    public void recordRuleInvocation(String ruleId) {
        metrics.recordRuleInvocation(ruleId);
    }

    public void setParameter(String name, Object value) {
        parameters.put(name, value);
    }

    @Override
    public void close() {
        objectsByClass.clear();
        objectsByTid.clear();
        attributeIndex.clear();
        parameters.clear();
    }
}
