package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.iom_j.Iom_jObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliReference;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class IomObjectIliWrapperTest {

    private static IomObject createObject() {
        IomObject obj = new Iom_jObject("Example.Topic.Dataset", "oid-1");
        obj.setattrvalue("title", "Test Title");
        obj.setattrvalue("count", "42");
        obj.setattrvalue("price", "19.95");
        obj.setattrvalue("active", "true");
        obj.setattrvalue("status", "published");
        obj.setattrvalue("pubDate", "2024-01-15");
        obj.setattrvalue("createdAt", "2024-01-15T14:30:00");
        return obj;
    }

    @Test
    void testTid() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals("oid-1", obj.tid());
    }

    @Test
    void testObjectTag() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals("Example.Topic.Dataset", obj.objectTag());
    }

    @Test
    void testIsDefined() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertTrue(obj.isDefined("title"));
        assertFalse(obj.isDefined("nonexistent"));
    }

    @Test
    void testValueCount() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals(1, obj.valueCount("title"));
        assertEquals(0, obj.valueCount("nonexistent"));
    }

    @Test
    void testText() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals("Test Title", obj.text("title"));
        assertNull(obj.text("nonexistent"));
    }

    @Test
    void testOptionalText() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals(Optional.of("Test Title"), obj.optionalText("title"));
        assertEquals(Optional.empty(), obj.optionalText("nonexistent"));
    }

    @Test
    void testNumber() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals(new BigDecimal("42"), obj.number("count"));
        assertEquals(new BigDecimal("19.95"), obj.number("price"));
        assertNull(obj.number("nonexistent"));
    }

    @Test
    void testNumberInvalidFormat() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertThrows(IllegalArgumentException.class, () -> obj.number("title"));
    }

    @Test
    void testOptionalNumber() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals(Optional.of(new BigDecimal("42")), obj.optionalNumber("count"));
        assertEquals(Optional.empty(), obj.optionalNumber("nonexistent"));
    }

    @Test
    void testBoolTrue() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertTrue(obj.bool("active"));
    }

    @Test
    void testBoolFalse() {
        IomObject raw = createObject();
        raw.setattrvalue("active", "false");
        IliObject obj = new IomObjectIliWrapper(raw);
        assertFalse(obj.bool("active"));
    }

    @Test
    void testBoolNull() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertNull(obj.bool("nonexistent"));
    }

    @Test
    void testBoolInvalid() {
        IomObject raw = createObject();
        raw.setattrvalue("active", "maybe");
        IliObject obj = new IomObjectIliWrapper(raw);
        assertThrows(IllegalArgumentException.class, () -> obj.bool("active"));
    }

    @Test
    void testEnumValue() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals("published", obj.enumValue("status"));
        assertNull(obj.enumValue("nonexistent"));
    }

    @Test
    void testDate() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals(LocalDate.of(2024, 1, 15), obj.date("pubDate"));
        assertNull(obj.date("nonexistent"));
    }

    @Test
    void testDateInvalidFormat() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertThrows(IllegalArgumentException.class, () -> obj.date("title"));
    }

    @Test
    void testDateTime() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals(LocalDateTime.of(2024, 1, 15, 14, 30, 0), obj.dateTime("createdAt"));
        assertNull(obj.dateTime("nonexistent"));
    }

    @Test
    void testDateTimeInvalidFormat() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertThrows(IllegalArgumentException.class, () -> obj.dateTime("title"));
    }

    @Test
    void testStruct() {
        IomObject raw = createObject();
        IomObject child = new Iom_jObject("Example.Topic.Contact", null);
        child.setattrvalue("name", "John Doe");
        raw.addattrobj("contact", child);

        IliObject obj = new IomObjectIliWrapper(raw);
        IliObject contact = obj.struct("contact");
        assertNotNull(contact);
        assertEquals("John Doe", contact.text("name"));
    }

    @Test
    void testStructNullForUndefined() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertNull(obj.struct("nonexistent"));
    }

    @Test
    void testStructures() {
        IomObject raw = createObject();
        for (int i = 0; i < 3; i++) {
            IomObject child = new Iom_jObject("Example.Topic.Contact", null);
            child.setattrvalue("name", "Contact " + i);
            raw.addattrobj("contacts", child);
        }

        IliObject obj = new IomObjectIliWrapper(raw);
        List<IliObject> contacts = obj.structures("contacts");
        assertEquals(3, contacts.size());
        assertEquals("Contact 0", contacts.get(0).text("name"));
        assertEquals("Contact 2", contacts.get(2).text("name"));
    }

    @Test
    void testStructuresEmptyForUndefined() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        List<IliObject> result = obj.structures("nonexistent");
        assertTrue(result.isEmpty());
    }

    @Test
    void testReference() {
        IomObject raw = createObject();
        IomObject refObj = new Iom_jObject("REF", null);
        refObj.setobjectrefoid("ref-oid-123");
        refObj.setobjectrefbid("basket-1");
        raw.addattrobj("parent", refObj);

        IliObject obj = new IomObjectIliWrapper(raw);
        IliReference ref = obj.reference("parent");
        assertNotNull(ref);
        assertEquals("ref-oid-123", ref.targetOid());
        assertEquals("basket-1", ref.targetBasketOid());
        assertTrue(ref.isExternal());
    }

    @Test
    void testRaw() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        assertEquals("Test Title", obj.raw("title"));
    }

    @Test
    void testUnwrap() {
        IomObject raw = createObject();
        IliObject obj = new IomObjectIliWrapper(raw);
        assertSame(raw, obj.unwrap());
    }

    @Test
    void testNullDelegateThrows() {
        assertThrows(IllegalArgumentException.class, () -> new IomObjectIliWrapper(null));
    }

    @Test
    void testToString() {
        IliObject obj = new IomObjectIliWrapper(createObject());
        String s = obj.toString();
        assertTrue(s.contains("Example.Topic.Dataset"));
        assertTrue(s.contains("oid-1"));
    }

    @Test
    void testEqualsAndHashCode() {
        IomObject raw = createObject();
        IliObject a = new IomObjectIliWrapper(raw);
        IliObject b = new IomObjectIliWrapper(raw);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
