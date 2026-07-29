package com.paramhunter.model;

import java.util.Objects;

public class Finding {
    private final String paramName;
    private final InjectionPoint injectionPoint;
    private final String evidenceType;
    private final int confidence;
    private final int statusCode;
    private final int contentLengthDelta;
    private final String request;
    private final String responseSnippet;

    public Finding(String paramName, InjectionPoint injectionPoint, String evidenceType,
                   int confidence, int statusCode, int contentLengthDelta,
                   String request, String responseSnippet) {
        this.paramName = paramName;
        this.injectionPoint = injectionPoint;
        this.evidenceType = evidenceType;
        this.confidence = confidence;
        this.statusCode = statusCode;
        this.contentLengthDelta = contentLengthDelta;
        this.request = request;
        this.responseSnippet = responseSnippet;
    }

    public String getParamName() { return paramName; }
    public InjectionPoint getInjectionPoint() { return injectionPoint; }
    public String getEvidenceType() { return evidenceType; }
    public int getConfidence() { return confidence; }
    public int getStatusCode() { return statusCode; }
    public int getContentLengthDelta() { return contentLengthDelta; }
    public String getRequest() { return request; }
    public String getResponseSnippet() { return responseSnippet; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Finding finding = (Finding) o;
        return paramName.equals(finding.paramName) && injectionPoint == finding.injectionPoint;
    }

    @Override
    public int hashCode() {
        return Objects.hash(paramName, injectionPoint);
    }
}
