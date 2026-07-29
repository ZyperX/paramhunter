package com.paramhunter.engine;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ResponseComparerTest {

    @Test
    void testDiffMapIdenticalBodies() {
        List<String> diff = ResponseComparer.diffMap("line1\nline2\nline3", "line1\nline2\nline3");
        assertEquals(3, diff.size());
    }

    @Test
    void testDiffMapDifferentBodies() {
        List<String> diff = ResponseComparer.diffMap("line1\nline2\nline3", "line1\nchanged\nline3");
        assertEquals(2, diff.size());
        assertEquals("line1", diff.get(0));
        assertEquals("line3", diff.get(1));
    }

    @Test
    void testDiffMapDifferentLengths() {
        List<String> diff = ResponseComparer.diffMap("line1\nline2", "line1\nline2\nline3");
        assertEquals(2, diff.size());
    }

    @Test
    void testStripHtmlTags() {
        assertEquals("Hello World", ResponseComparer.stripHtmlTags("<p>Hello World</p>"));
        assertEquals("", ResponseComparer.stripHtmlTags(null));
    }

    @Test
    void testExtractHeaderNames() {
        String headers = "Content-Type: text/html\nX-Custom: value\nServer: nginx";
        List<String> names = ResponseComparer.extractHeaderNames(headers);
        assertTrue(names.contains("content-type"));
        assertTrue(names.contains("x-custom"));
        assertTrue(names.contains("server"));
        assertEquals(3, names.size());
    }

    @Test
    void testExtractRedirectUrl() {
        String headers = "Location: https://example.com/login\nContent-Type: text/html";
        String url = ResponseComparer.extractRedirectUrl(302, headers);
        assertEquals("https://example.com/login", url);
    }

    @Test
    void testExtractRedirectUrlNoRedirect() {
        String headers = "Content-Type: text/html";
        String url = ResponseComparer.extractRedirectUrl(200, headers);
        assertEquals("", url);
    }

    @Test
    void testExtractWords() {
        String body = "hello world foo_bar test123";
        List<String> words = ResponseComparer.extractWords(body);
        assertTrue(words.contains("hello"));
        assertTrue(words.contains("world"));
        assertTrue(words.contains("foo_bar"));
        assertTrue(words.contains("test123"));
    }
}
