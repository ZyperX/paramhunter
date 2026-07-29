package com.paramhunter.engine;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.Http;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class RequestSender {
    private final Http http;
    private final AtomicInteger activeRequests = new AtomicInteger(0);
    private volatile boolean killSwitch = false;

    public RequestSender(Http http) {
        this.http = http;
    }

    public void kill() {
        this.killSwitch = true;
    }

    public boolean isKilled() {
        return killSwitch;
    }

    public void reset() {
        this.killSwitch = false;
    }

    public static class RequestResult {
        public final int statusCode;
        public final long contentLength;
        public final String body;
        public final String headers;
        public final String redirectUrl;
        public final HttpRequestResponse raw;

        public RequestResult(int statusCode, long contentLength, String body,
                             String headers, String redirectUrl, HttpRequestResponse raw) {
            this.statusCode = statusCode;
            this.contentLength = contentLength;
            this.body = body;
            this.headers = headers;
            this.redirectUrl = redirectUrl;
            this.raw = raw;
        }
    }

    public RequestResult sendRequest(String method, String url, Map<String, String> params,
                                     String baseHeaders, String baseBody,
                                     InjectionStyle injectionStyle, int timeoutMs) {
        if (killSwitch) return null;

        try {
            HttpRequest request = buildRequest(method, url, params, baseHeaders, baseBody, injectionStyle);
            activeRequests.incrementAndGet();

            HttpRequestResponse response = http.sendRequest(request);

            activeRequests.decrementAndGet();

            if (response == null || response.response() == null) {
                return new RequestResult(0, 0, "", "", "", null);
            }

            HttpResponse httpResponse = response.response();
            int statusCode = httpResponse.statusCode();
            String body = httpResponse.bodyToString();
            String headersStr = httpResponse.headers().stream()
                    .map(h -> h.name() + ": " + h.value())
                    .collect(Collectors.joining("\n"));
            long contentLength = body != null ? body.length() : 0;
            String redirectUrl = ResponseComparer.extractRedirectUrl(statusCode, headersStr);

            return new RequestResult(statusCode, contentLength, body, headersStr, redirectUrl, response);
        } catch (Exception e) {
            activeRequests.decrementAndGet();
            return new RequestResult(0, 0, "", "", "", null);
        }
    }

    private HttpRequest buildRequest(String method, String url, Map<String, String> params,
                                     String baseHeaders, String baseBody,
                                     InjectionStyle injectionStyle) {
        String finalUrl = url;
        String finalBody = baseBody != null ? baseBody : "";

        switch (injectionStyle) {
            case QUERY_STRING:
                finalUrl = appendQueryParams(url, params);
                break;
            case FORM_BODY:
                finalBody = appendFormParams(baseBody, params);
                break;
            case JSON_BODY:
                finalBody = appendJsonParams(baseBody, params);
                break;
        }

        HttpRequest request;
        if ("GET".equalsIgnoreCase(method)) {
            request = HttpRequest.httpRequestFromUrl(finalUrl);
        } else {
            request = HttpRequest.httpRequestFromUrl(finalUrl).withBody(finalBody);
        }

        if (baseHeaders != null && !baseHeaders.isEmpty()) {
            for (String headerLine : baseHeaders.split("\n", -1)) {
                String trimmed = headerLine.trim();
                if (!trimmed.isEmpty() && trimmed.contains(":")) {
                    int colonIdx = trimmed.indexOf(':');
                    String name = trimmed.substring(0, colonIdx).trim();
                    String value = trimmed.substring(colonIdx + 1).trim();
                    if (!name.equalsIgnoreCase("Host") && !name.equalsIgnoreCase("Content-Length")) {
                        request = request.withAddedHeader(name, value);
                    }
                }
            }
        }

        return request;
    }

    private String appendQueryParams(String url, Map<String, String> params) {
        StringBuilder sb = new StringBuilder(url);
        boolean hasQuery = url.contains("?");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            sb.append(hasQuery ? '&' : '?');
            hasQuery = true;
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    private String appendFormParams(String existingBody, Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        if (existingBody != null && !existingBody.isEmpty()) {
            sb.append(existingBody);
            if (!existingBody.endsWith("&")) sb.append('&');
        }
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (sb.length() > 0 && !(existingBody != null && !existingBody.isEmpty()
                    && sb.charAt(sb.length() - 1) == '&')) {
                // already handled
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue()).append('&');
        }
        if (sb.length() > 0 && sb.charAt(sb.length() - 1) == '&') {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }

    private String appendJsonParams(String jsonTemplate, Map<String, String> params) {
        if (jsonTemplate != null && jsonTemplate.contains("$arjun$")) {
            StringBuilder paramsJson = new StringBuilder();
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (paramsJson.length() > 0) paramsJson.append(", ");
                paramsJson.append('"').append(entry.getKey()).append('"')
                        .append(": \"").append(entry.getValue()).append('"');
            }
            return jsonTemplate.replace("$arjun$", paramsJson.toString());
        }
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (i++ > 0) sb.append(", ");
            sb.append('"').append(entry.getKey()).append('"')
                    .append(": \"").append(entry.getValue()).append('"');
        }
        sb.append('}');
        return sb.toString();
    }

    public enum InjectionStyle {
        QUERY_STRING,
        FORM_BODY,
        JSON_BODY
    }
}
