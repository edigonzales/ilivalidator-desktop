package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ValidationMetrics {

    private final Map<String, Long> ruleInvocations = new LinkedHashMap<>();
    private final Map<String, Long> ruleExecutionTimesNanos = new LinkedHashMap<>();
    private long contextBuildTimeNanos;
    private int totalObjects;
    private int indexedClasses;
    private long queryCount;
    private long indexLookupCount;

    void recordRuleInvocation(String ruleId) {
        ruleInvocations.merge(ruleId, 1L, Long::sum);
    }

    void recordRuleExecutionTime(String ruleId, long nanos) {
        ruleExecutionTimesNanos.merge(ruleId, nanos, Long::sum);
    }

    void setContextBuildTimeNanos(long contextBuildTimeNanos) {
        this.contextBuildTimeNanos = contextBuildTimeNanos;
    }

    void setTotalObjects(int totalObjects) {
        this.totalObjects = totalObjects;
    }

    void setIndexedClasses(int indexedClasses) {
        this.indexedClasses = indexedClasses;
    }

    void incrementQueryCount() {
        queryCount++;
    }

    void incrementIndexLookupCount() {
        indexLookupCount++;
    }

    public long contextBuildTimeMs() {
        return contextBuildTimeNanos / 1_000_000;
    }

    public int totalObjects() {
        return totalObjects;
    }

    public int indexedClasses() {
        return indexedClasses;
    }

    public long queryCount() {
        return queryCount;
    }

    public long indexLookupCount() {
        return indexLookupCount;
    }

    public Map<String, Long> ruleInvocations() {
        return Collections.unmodifiableMap(ruleInvocations);
    }

    public Map<String, Long> ruleExecutionTimesMs() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (var entry : ruleExecutionTimesNanos.entrySet()) {
            result.put(entry.getKey(), entry.getValue() / 1_000_000);
        }
        return Collections.unmodifiableMap(result);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("contextBuildTimeMs", contextBuildTimeMs());
        map.put("totalObjects", totalObjects);
        map.put("indexedClasses", indexedClasses);
        map.put("queryCount", queryCount);
        map.put("indexLookupCount", indexLookupCount);
        map.put("ruleInvocations", ruleInvocations());
        map.put("ruleExecutionTimesMs", ruleExecutionTimesMs());
        return Collections.unmodifiableMap(map);
    }
}
