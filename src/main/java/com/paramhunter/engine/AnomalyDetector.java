package com.paramhunter.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnomalyDetector {

    public static class Factors {
        public Integer sameCode;
        public List<String> sameHeaders;
        public String sameRedirect;
        public String sameBody;
        public Integer sameLineCount;
        public String samePlainText;
        public List<String> linesDiff;
        public List<String> wordsInResponse;
        public Boolean valueMissing;

        public Factors() {
            this.sameCode = null;
            this.sameHeaders = null;
            this.sameRedirect = null;
            this.sameBody = null;
            this.sameLineCount = null;
            this.samePlainText = null;
            this.linesDiff = null;
            this.wordsInResponse = new ArrayList<>();
            this.valueMissing = null;
        }

        public boolean hasAnyDefined() {
            return sameCode != null || sameHeaders != null || sameBody != null
                    || sameLineCount != null || samePlainText != null
                    || linesDiff != null || valueMissing != null;
        }
    }

    public static Factors define(ResponseComparer.ResponseSignature sig1,
                                  ResponseComparer.ResponseSignature sig2,
                                  String canaryParam, String canaryValue,
                                  List<String> wordlist) {
        Factors factors = new Factors();

        if (sig1.statusCode == sig2.statusCode) {
            factors.sameCode = sig1.statusCode;
        }
        if (sig1.headerNames.equals(sig2.headerNames)) {
            factors.sameHeaders = new ArrayList<>(sig1.headerNames);
        }
        if (sig1.redirectUrl.equals(sig2.redirectUrl)) {
            factors.sameRedirect = sig1.redirectUrl;
        }
        if (sig1.body.equals(sig2.body)) {
            factors.sameBody = sig1.body;
        }
        if (sig1.lineCount == sig2.lineCount) {
            factors.sameLineCount = sig1.lineCount;
        }
        if (sig1.plainTextBody.equals(sig2.plainTextBody)) {
            factors.samePlainText = sig1.plainTextBody;
        }
        if (sig1.body != null && sig2.body != null && !sig1.body.isEmpty() && !sig2.body.isEmpty()) {
            List<String> common = ResponseComparer.diffMap(sig1.body, sig2.body);
            if (!common.isEmpty()) {
                factors.linesDiff = common;
            }
        }

        factors.wordsInResponse = new ArrayList<>(sig2.wordsInBody);

        if (canaryParam != null && !sig2.body.contains(canaryParam)) {
            factors.wordsInResponse.removeIf(w -> w.equalsIgnoreCase(canaryParam)
                    || w.equalsIgnoreCase(canaryValue));
        }

        return factors;
    }

    public static AnomalyResult compare(ResponseComparer.ResponseSignature response,
                                         Factors factors,
                                         Map<String, String> params) {
        if (!factors.hasAnyDefined()) {
            return AnomalyResult.noAnomaly();
        }

        if (factors.sameCode != null && response.statusCode != factors.sameCode) {
            return new AnomalyResult("status_code_change", params,
                    "HTTP status code changed from " + factors.sameCode + " to " + response.statusCode);
        }

        if (factors.sameHeaders != null) {
            List<String> currentHeaders = response.headerNames;
            if (!currentHeaders.equals(factors.sameHeaders)) {
                return new AnomalyResult("headers_changed", params, "Response headers changed");
            }
        }

        if (factors.sameRedirect != null && !response.redirectUrl.equals(factors.sameRedirect)) {
            return new AnomalyResult("redirect_changed", params,
                    "Redirect changed from " + factors.sameRedirect + " to " + response.redirectUrl);
        }

        if (factors.sameBody != null && !response.body.equals(factors.sameBody)) {
            return new AnomalyResult("body_changed", params, "Response body changed");
        }

        if (factors.sameLineCount != null && response.lineCount != factors.sameLineCount) {
            return new AnomalyResult("line_count_changed", params,
                    "Line count changed from " + factors.sameLineCount + " to " + response.lineCount);
        }

        if (factors.samePlainText != null && !response.plainTextBody.equals(factors.samePlainText)) {
            return new AnomalyResult("plaintext_changed", params, "Plain text content changed");
        }

        if (factors.linesDiff != null && response.body != null) {
            for (String commonLine : factors.linesDiff) {
                if (!response.body.contains(commonLine)) {
                    return new AnomalyResult("line_missing", params,
                            "Common line no longer present in response");
                }
            }
        }

        for (Map.Entry<String, String> param : params.entrySet()) {
            String pName = param.getKey();
            String pValue = param.getValue();

            if (pName.length() >= 4 && !factors.wordsInResponse.contains(pName)) {
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                        "[\"'\\s]" + java.util.regex.Pattern.quote(pName) + "[\"'\\s]");
                if (pattern.matcher(response.body).find()) {
                    return new AnomalyResult("param_reflection", Map.of(pName, pValue),
                            "Parameter name '" + pName + "' reflected in response");
                }
            }

            if (pValue != null && pValue.length() == 6) {
                java.util.regex.Pattern valuePattern = java.util.regex.Pattern.compile(
                        "[\"'\\s]" + java.util.regex.Pattern.quote(pValue) + "[\"'\\s]");
                if (valuePattern.matcher(response.body).find()) {
                    return new AnomalyResult("value_reflection", Map.of(pName, pValue),
                            "Canary value '" + pValue + "' reflected in response");
                }
            }
        }

        return AnomalyResult.noAnomaly();
    }

    public static class AnomalyResult {
        public final String reason;
        public final Map<String, String> triggeredParams;
        public final String description;
        public final boolean isAnomaly;

        public AnomalyResult(String reason, Map<String, String> triggeredParams, String description) {
            this.reason = reason;
            this.triggeredParams = triggeredParams;
            this.description = description;
            this.isAnomaly = true;
        }

        private AnomalyResult() {
            this.reason = "";
            this.triggeredParams = new HashMap<>();
            this.description = "";
            this.isAnomaly = false;
        }

        public static AnomalyResult noAnomaly() {
            return new AnomalyResult();
        }
    }
}
