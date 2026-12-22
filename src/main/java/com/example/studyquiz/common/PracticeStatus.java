package com.example.studyquiz.common;

import java.util.List;

public final class PracticeStatus {

    public static final String NOT_STARTED = "NOT_STARTED";
    public static final String DOING = "DOING";
    public static final String SUBMITTED = "SUBMITTED";
    public static final String GRADED = "GRADED";
    public static final String EXPIRED = "EXPIRED";

    public static final List<String> ALL = List.of(NOT_STARTED, DOING, SUBMITTED, GRADED, EXPIRED);

    private PracticeStatus() {
    }

    public static boolean isValid(String status) {
        return status != null && ALL.contains(status);
    }
}
