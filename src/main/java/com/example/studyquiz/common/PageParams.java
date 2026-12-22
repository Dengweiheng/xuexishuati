package com.example.studyquiz.common;

public final class PageParams {

    public static final int MAX_PAGE_SIZE = 100;

    private PageParams() {
    }

    public static void validate(int pageNum, int pageSize) {
        if (pageNum < 1) {
            throw new BusinessException(400, "pageNum 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BusinessException(400, "pageSize 必须在 1 到 " + MAX_PAGE_SIZE + " 之间");
        }
    }
}
