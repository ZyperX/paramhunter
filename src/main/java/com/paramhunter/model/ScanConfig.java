package com.paramhunter.model;

import java.util.List;

public class ScanConfig {
    private String method;
    private String url;
    private String headers;
    private String body;
    private List<InjectionPoint> enabledInjectionPoints;
    private WordlistSize wordlistSize;
    private String customWordlistPath;
    private int chunkSize;
    private boolean autoChunkSize;
    private int concurrency;
    private int requestDelayMs;
    private int timeoutMs;
    private int stableBaselineRetries;
    private boolean restrictToScope;
    private boolean includeReflectionSignals;
    private boolean enableHeaderCookieFuzzing;
    private List<String> customHeaders;
    private boolean seedFromRequest;

    public enum WordlistSize {
        SMALL, MEDIUM, LARGE, CUSTOM
    }

    public static ScanConfig createDefault() {
        ScanConfig config = new ScanConfig();
        config.method = "GET";
        config.url = "";
        config.headers = "";
        config.body = "";
        config.enabledInjectionPoints = List.of(InjectionPoint.QUERY, InjectionPoint.BODY);
        config.wordlistSize = WordlistSize.MEDIUM;
        config.customWordlistPath = null;
        config.chunkSize = 250;
        config.autoChunkSize = true;
        config.concurrency = 10;
        config.requestDelayMs = 0;
        config.timeoutMs = 10000;
        config.stableBaselineRetries = 3;
        config.restrictToScope = true;
        config.includeReflectionSignals = true;
        config.enableHeaderCookieFuzzing = false;
        config.customHeaders = List.of();
        config.seedFromRequest = true;
        return config;
    }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getHeaders() { return headers; }
    public void setHeaders(String headers) { this.headers = headers; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public List<InjectionPoint> getEnabledInjectionPoints() { return enabledInjectionPoints; }
    public void setEnabledInjectionPoints(List<InjectionPoint> enabledInjectionPoints) { this.enabledInjectionPoints = enabledInjectionPoints; }
    public WordlistSize getWordlistSize() { return wordlistSize; }
    public void setWordlistSize(WordlistSize wordlistSize) { this.wordlistSize = wordlistSize; }
    public String getCustomWordlistPath() { return customWordlistPath; }
    public void setCustomWordlistPath(String customWordlistPath) { this.customWordlistPath = customWordlistPath; }
    public int getChunkSize() { return chunkSize; }
    public void setChunkSize(int chunkSize) { this.chunkSize = chunkSize; }
    public boolean isAutoChunkSize() { return autoChunkSize; }
    public void setAutoChunkSize(boolean autoChunkSize) { this.autoChunkSize = autoChunkSize; }
    public int getConcurrency() { return concurrency; }
    public void setConcurrency(int concurrency) { this.concurrency = concurrency; }
    public int getRequestDelayMs() { return requestDelayMs; }
    public void setRequestDelayMs(int requestDelayMs) { this.requestDelayMs = requestDelayMs; }
    public int getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
    public int getStableBaselineRetries() { return stableBaselineRetries; }
    public void setStableBaselineRetries(int stableBaselineRetries) { this.stableBaselineRetries = stableBaselineRetries; }
    public boolean isRestrictToScope() { return restrictToScope; }
    public void setRestrictToScope(boolean restrictToScope) { this.restrictToScope = restrictToScope; }
    public boolean isIncludeReflectionSignals() { return includeReflectionSignals; }
    public void setIncludeReflectionSignals(boolean includeReflectionSignals) { this.includeReflectionSignals = includeReflectionSignals; }
    public boolean isEnableHeaderCookieFuzzing() { return enableHeaderCookieFuzzing; }
    public void setEnableHeaderCookieFuzzing(boolean enableHeaderCookieFuzzing) { this.enableHeaderCookieFuzzing = enableHeaderCookieFuzzing; }
    public List<String> getCustomHeaders() { return customHeaders; }
    public void setCustomHeaders(List<String> customHeaders) { this.customHeaders = customHeaders; }
    public boolean isSeedFromRequest() { return seedFromRequest; }
    public void setSeedFromRequest(boolean seedFromRequest) { this.seedFromRequest = seedFromRequest; }
}
