package com.example.studyquiz.common;

public final class Role {

    public static final String ADMIN = "ADMIN";
    public static final String STUDENT = "STUDENT";
    /** 教研审核员：只读查看题库、全部练习记录与统计，不能修改数据 */
    public static final String REVIEWER = "REVIEWER";

    private Role() {
    }

    /** 管理员与教研审核员可查看全部练习单与统计 */
    public static boolean canViewAll(String role) {
        return ADMIN.equals(role) || REVIEWER.equals(role);
    }
}
