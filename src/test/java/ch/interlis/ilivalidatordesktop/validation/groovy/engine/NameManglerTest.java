package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NameManglerTest {

    @Test
    void simpleId() {
        assertEquals("Rule_title_present", NameMangler.toViewName("title-present"));
    }

    @Test
    void idWithDots() {
        assertEquals("Rule_catalog_rules_id", NameMangler.toViewName("catalog.rules.id"));
    }

    @Test
    void alphanumericOnly() {
        assertEquals("Rule_id123", NameMangler.toViewName("id123"));
    }

    @Test
    void dashesAndDotsReplaced() {
        String result = NameMangler.toViewName("a-b.c-d");
        assertEquals("Rule_a_b_c_d", result);
    }

    @Test
    void startsWithDigit() {
        assertEquals("Rule_123test", NameMangler.toViewName("123test"));
    }

    @Test
    void nullInputThrows() {
        assertThrows(IllegalArgumentException.class, () -> NameMangler.toViewName(null));
    }

    @Test
    void emptyInputThrows() {
        assertThrows(IllegalArgumentException.class, () -> NameMangler.toViewName(""));
    }

    @Test
    void collisionGetsResolved() {
        List<RuleId> ids = List.of(
            new RuleId("a-b"),
            new RuleId("a_b")
        );

        List<String> viewNames = NameMangler.toUniqueViewNames(ids);
        assertEquals(2, viewNames.size());
        assertNotEquals(viewNames.get(0), viewNames.get(1));
    }

    @Test
    void noCollisionReturnsSimple() {
        List<RuleId> ids = List.of(
            new RuleId("title-present"),
            new RuleId("identifier-unique"),
            new RuleId("publication-date")
        );

        List<String> viewNames = NameMangler.toUniqueViewNames(ids);
        assertEquals(3, viewNames.size());
        assertEquals(new HashSet<>(viewNames).size(), viewNames.size());
    }

    @Test
    void allNamesStartWithLetter() {
        List<RuleId> ids = List.of(
            new RuleId("test-regular"),
            new RuleId("another-underscore")
        );

        List<String> viewNames = NameMangler.toUniqueViewNames(ids);
        for (String name : viewNames) {
            assertTrue(Character.isLetter(name.charAt(0)),
                "Name should start with a letter: " + name);
        }
    }

    @Test
    void allNamesContainOnlySafeChars() {
        List<RuleId> ids = List.of(
            new RuleId("complex-id-with-hyphens"),
            new RuleId("another.one-with.mixed")
        );

        List<String> viewNames = NameMangler.toUniqueViewNames(ids);
        for (String name : viewNames) {
            assertTrue(name.matches("[a-zA-Z][a-zA-Z0-9_]*"),
                "Name contains invalid chars: " + name);
        }
    }
}
