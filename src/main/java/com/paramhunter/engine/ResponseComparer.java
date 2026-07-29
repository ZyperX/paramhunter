package com.paramhunter.engine;

import java.util.ArrayList;
import java.util.List;

public class ResponseComparer {

    public static class ResponseSignature {
        public final int statusCode;
        public final long contentLength;
        public final List<String> headerNames;
        public final String redirectUrl;
        public final String body;
        public final String plainTextBody;
        public final int lineCount;
        public final List<String> commonLines;
        public final List<String> wordsInBody;

        public ResponseSignature(int statusCode, long contentLength, List<String> headerNames,
                                 String redirectUrl, String body, String plainTextBody,
                                 int lineCount, List<String> commonLines, List<String> wordsInBody) {
            this.statusCode = statusCode;
            this.contentLength = contentLength;
            this.headerNames = headerNames;
            this.redirectUrl = redirectUrl;
            this.body = body;
            this.plainTextBody = plainTextBody;
            this.lineCount = lineCount;
            this.commonLines = commonLines;
            this.wordsInBody = wordsInBody;
        }
    }

    public static List<String> diffMap(String body1, String body2) {
        List<String> common = new ArrayList<>();
        String[] lines1 = body1.split("\n", -1);
        String[] lines2 = body2.split("\n", -1);
        int minLen = Math.min(lines1.length, lines2.length);
        for (int i = 0; i < minLen; i++) {
            if (lines1[i].equals(lines2[i])) {
                common.add(lines1[i]);
            }
        }
        return common;
    }

    public static String stripHtmlTags(String html) {
        if (html == null) return "";
        return html.replaceAll("<[^>]*>", "").trim();
    }

    public static List<String> extractHeaderNames(String headers) {
        List<String> names = new ArrayList<>();
        if (headers == null || headers.isEmpty()) return names;
        String[] lines = headers.split("\n", -1);
        for (String line : lines) {
            int colonIdx = line.indexOf(':');
            if (colonIdx > 0) {
                names.add(line.substring(0, colonIdx).trim().toLowerCase());
            }
        }
        return names;
    }

    public static String extractRedirectUrl(int statusCode, String headers) {
        if (statusCode < 300 || statusCode >= 400) return "";
        if (headers == null) return "";
        for (String line : headers.split("\n", -1)) {
            if (line.toLowerCase().startsWith("location:")) {
                return line.substring(line.indexOf(':') + 1).trim();
            }
        }
        return "";
    }

    public static List<String> extractWords(String body) {
        List<String> words = new ArrayList<>();
        if (body == null) return words;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[A-Za-z][A-Za-z0-9_]*").matcher(body);
        while (m.find()) {
            words.add(m.group());
        }
        return words;
    }
}
