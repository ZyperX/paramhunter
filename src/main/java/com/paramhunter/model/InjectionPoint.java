package com.paramhunter.model;

public enum InjectionPoint {
    QUERY("Query params"),
    BODY("Body params (form)"),
    JSON("JSON body"),
    HEADERS("Headers"),
    COOKIES("Cookies");

    private final String displayName;

    InjectionPoint(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
