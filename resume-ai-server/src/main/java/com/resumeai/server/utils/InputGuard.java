package com.resumeai.server.utils;

import com.resumeai.common.exception.BusinessException;

public final class InputGuard {
    private InputGuard() {}

    public static void maxLength(String value, int max, String fieldName) {
        if (value != null && value.length() > max) {
            throw new BusinessException(fieldName + " \u5185\u5bb9\u8fc7\u957f\uff0c\u6700\u591a\u5141\u8bb8 " + max + " \u4e2a\u5b57\u7b26");
        }
    }
}
