package com.paramhunter.engine;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CanaryGeneratorTest {

    @Test
    void testRandomCanaryValueLength() {
        String value = CanaryGenerator.randomCanaryValue();
        assertEquals(6, value.length());
        assertTrue(value.matches("\\d{6}"));
    }

    @Test
    void testRandomCanaryParamNameFormat() {
        String name = CanaryGenerator.randomCanaryParamName();
        assertTrue(name.startsWith("z"));
        assertEquals(6, name.length());
    }

    @Test
    void testPopulateCanaryValues() {
        List<String> names = List.of("id", "name", "token");
        Map<String, String> populated = CanaryGenerator.populateCanaryValues(names);

        assertEquals(3, populated.size());
        assertEquals("000000", populated.get("id"));
        assertEquals("000001", populated.get("name"));
        assertEquals("000002", populated.get("token"));
    }

    @Test
    void testPopulateLargeSet() {
        List<String> names = List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j");
        Map<String, String> populated = CanaryGenerator.populateCanaryValues(names);

        assertEquals("000009", populated.get("j"));
        assertEquals("000000", populated.get("a"));
    }
}
