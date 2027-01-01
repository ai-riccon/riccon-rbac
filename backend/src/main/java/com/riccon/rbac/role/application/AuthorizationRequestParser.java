package com.riccon.rbac.role.application;

import java.util.regex.Pattern;

import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 授权查询接口参数解析与格式校验助手：不合法请求参数统一返回 100001。
 */
final class AuthorizationRequestParser {

    private static final Pattern OWNER_ID_PATTERN = Pattern.compile("^(0|[1-9][0-9]*)$");
    private static final int MAX_PERMISSION_CODE_LENGTH = 100;

    private AuthorizationRequestParser() {
    }

    static String parseOwnerId(String value) {
        if (value == null || !OWNER_ID_PATTERN.matcher(value).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return value;
    }

    static String parsePermissionCode(String value) {
        if (value == null || value.isBlank() || value.length() > MAX_PERMISSION_CODE_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return value;
    }
}
