package com.paramhunter.engine;

import com.paramhunter.engine.AnomalyDetector.AnomalyResult;
import com.paramhunter.engine.AnomalyDetector.Factors;
import com.paramhunter.engine.ResponseComparer.ResponseSignature;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class AnomalyDetectorTest {

    private ResponseSignature makeSignature(int statusCode, String body, List<String> headers) {
        String plainText = ResponseComparer.stripHtmlTags(body);
        int lineCount = body != null ? body.split("\n", -1).length : 0;
        String redirect = "";
        List<String> words = ResponseComparer.extractWords(body);
        return new ResponseSignature(statusCode, body != null ? body.length() : 0,
                headers, redirect, body, plainText, lineCount, Collections.emptyList(), words);
    }

    @Test
    void testDefineBaseline() {
        ResponseSignature sig1 = makeSignature(200, "Hello world\nLine two", List.of("content-type", "server"));
        ResponseSignature sig2 = makeSignature(200, "Hello world\nLine two", List.of("content-type", "server"));

        Factors factors = AnomalyDetector.define(sig1, sig2, null, null, Collections.emptyList());
        assertNotNull(factors);
        assertEquals(200, factors.sameCode.intValue());
        assertNotNull(factors.sameBody);
        assertEquals(2, factors.sameLineCount.intValue());
    }

    @Test
    void testDetectStatusCodeChange() {
        ResponseSignature sig1 = makeSignature(200, "body", List.of("content-type"));
        ResponseSignature sig2 = makeSignature(200, "body", List.of("content-type"));
        Factors factors = AnomalyDetector.define(sig1, sig2, null, null, Collections.emptyList());

        ResponseSignature testSig = makeSignature(404, "body", List.of("content-type"));
        AnomalyResult result = AnomalyDetector.compare(testSig, factors, Map.of("test", "000000"));

        assertTrue(result.isAnomaly);
        assertEquals("status_code_change", result.reason);
    }

    @Test
    void testDetectBodyChange() {
        ResponseSignature sig1 = makeSignature(200, "Hello world", List.of("content-type"));
        ResponseSignature sig2 = makeSignature(200, "Hello world", List.of("content-type"));
        Factors factors = AnomalyDetector.define(sig1, sig2, null, null, Collections.emptyList());

        ResponseSignature testSig = makeSignature(200, "Different body", List.of("content-type"));
        AnomalyResult result = AnomalyDetector.compare(testSig, factors, Map.of("test", "000000"));

        assertTrue(result.isAnomaly);
        assertEquals("body_changed", result.reason);
    }

    @Test
    void testNoAnomalyWhenIdentical() {
        ResponseSignature sig1 = makeSignature(200, "Hello world\nLine two", List.of("content-type"));
        ResponseSignature sig2 = makeSignature(200, "Hello world\nLine two", List.of("content-type"));
        Factors factors = AnomalyDetector.define(sig1, sig2, null, null, Collections.emptyList());

        ResponseSignature testSig = makeSignature(200, "Hello world\nLine two", List.of("content-type"));
        AnomalyResult result = AnomalyDetector.compare(testSig, factors, Map.of("test", "000000"));

        assertFalse(result.isAnomaly);
    }

    @Test
    void testDetectCanaryValueReflection() {
        Factors factors = new Factors();
        factors.sameCode = 200;
        factors.sameHeaders = List.of("content-type");
        factors.wordsInResponse = new ArrayList<>();

        ResponseSignature testSig = makeSignature(200, "prefix 000042 suffix", List.of("content-type"));
        AnomalyResult result = AnomalyDetector.compare(testSig, factors, Map.of("testparam", "000042"));

        assertTrue(result.isAnomaly);
        assertEquals("value_reflection", result.reason);
    }

    @Test
    void testFactorsNullHandling() {
        Factors f = new Factors();
        assertFalse(f.hasAnyDefined());

        f.sameCode = 200;
        assertTrue(f.hasAnyDefined());
    }
}
