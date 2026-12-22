package com.example.studyquiz.common;

import java.util.List;

public final class WrongStatus {

    public static final String UNRESOLVED = "UNRESOLVED";
    public static final String MASTERED = "MASTERED";

    public static final List<String> ALL = List.of(UNRESOLVED, MASTERED);

    private WrongStatus() {
    }

    public static boolean isValid(String status) {
        return status != null && ALL.contains(status);
    }
}
