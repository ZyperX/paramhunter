package com.paramhunter.util;

import com.paramhunter.model.Finding;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.List;

public class ExportUtils {

    public static String toCsv(List<Finding> findings) {
        StringBuilder sb = new StringBuilder();
        sb.append("Parameter,Injection Point,Evidence Type,Confidence,Status Code,Length Delta\n");
        for (Finding f : findings) {
            sb.append(escapeCsv(f.getParamName())).append(',');
            sb.append(escapeCsv(f.getInjectionPoint().getDisplayName())).append(',');
            sb.append(escapeCsv(f.getEvidenceType())).append(',');
            sb.append(f.getConfidence()).append(',');
            sb.append(f.getStatusCode()).append(',');
            sb.append(f.getContentLengthDelta()).append('\n');
        }
        return sb.toString();
    }

    public static String toJson(List<Finding> findings) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        return gson.toJson(findings);
    }

    public static String toMarkdown(List<Finding> findings) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ParamHunter Results\n\n");
        sb.append("| Parameter | Injection Point | Evidence | Confidence | Status Code |\n");
        sb.append("|----------|----------------|----------|-----------|-------------|\n");
        for (Finding f : findings) {
            sb.append('|').append(f.getParamName()).append('|');
            sb.append(f.getInjectionPoint().getDisplayName()).append('|');
            sb.append(f.getEvidenceType()).append('|');
            sb.append(f.getConfidence()).append('|');
            sb.append(f.getStatusCode()).append("|\n");
        }
        return sb.toString();
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
