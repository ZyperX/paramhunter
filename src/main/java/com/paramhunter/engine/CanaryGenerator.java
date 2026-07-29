package com.paramhunter.engine;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CanaryGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CANARY_LENGTH = 6;

    public static String randomCanaryValue() {
        StringBuilder sb = new StringBuilder(CANARY_LENGTH);
        for (int i = 0; i < CANARY_LENGTH; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    public static String randomCanaryParamName() {
        return "z" + randomCanaryValue().substring(0, 5);
    }

    public static Map<String, String> populateCanaryValues(List<String> paramNames) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < paramNames.size(); i++) {
            String value = String.format("%06d", i);
            result.put(paramNames.get(i), value);
        }
        return result;
    }
}
