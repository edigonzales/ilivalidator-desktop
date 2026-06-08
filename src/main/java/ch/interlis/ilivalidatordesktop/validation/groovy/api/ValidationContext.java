package ch.interlis.ilivalidatordesktop.validation.groovy.api;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.IomObjectIliWrapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public interface ValidationContext {

    Iterable<IliObject> objects(String scopedClassName);

    long count(String scopedClassName);

    long count(String scopedClassName, Predicate<IliObject> predicate);

    boolean exists(String scopedClassName, Predicate<IliObject> predicate);

    boolean exists(String scopedClassName, String attributeName, Object expectedValue);

    Optional<IliObject> findByTid(String tid);

    Object parameter(String name);

    boolean unique(Collection<String> scopedClassNames, String attributeName, Object value);

    List<IliObject> findAll(String scopedClassName, Predicate<IliObject> predicate);

    default Map<String, Object> metrics() {
        return Collections.emptyMap();
    }

    static IliObject wrap(ch.interlis.iom.IomObject iomObject) {
        if (iomObject == null) {
            return null;
        }
        return new IomObjectIliWrapper(iomObject);
    }
}
