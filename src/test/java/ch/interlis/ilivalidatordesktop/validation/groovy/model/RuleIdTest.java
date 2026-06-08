package ch.interlis.ilivalidatordesktop.validation.groovy.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RuleIdTest {

    @Test
    void validIds() {
        assertDoesNotThrow(() -> new RuleId("my-rule"));
        assertDoesNotThrow(() -> new RuleId("a"));
        assertDoesNotThrow(() -> new RuleId("rule_1"));
        assertDoesNotThrow(() -> new RuleId("my.rule"));
        assertDoesNotThrow(() -> new RuleId("title-present"));
        assertDoesNotThrow(() -> new RuleId("identifier-unique"));
        assertDoesNotThrow(() -> new RuleId("A"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "\n"})
    void blankIdsAreRejected(String badId) {
        assertThrows(IllegalArgumentException.class, () -> new RuleId(badId));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1-rule", "123", "my rule", "rule@"})
    void invalidIdsAreRejected(String badId) {
        assertThrows(IllegalArgumentException.class, () -> new RuleId(badId));
    }

    @Test
    void toStringReturnsValue() {
        assertEquals("my-rule", new RuleId("my-rule").toString());
    }

    @Test
    void recordEquality() {
        assertEquals(new RuleId("test"), new RuleId("test"));
        assertNotEquals(new RuleId("a"), new RuleId("b"));
    }
}
