package com.riccon.rbac.user.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserError;
import com.riccon.rbac.user.domain.UserRuleException;

/**
 * 用户接口参数解析与格式校验助手：格式/长度非法返回 100001，业务字段缺失/非法返回 120002/120006 等。
 */
final class UserRequestParser {

    private static final int MAX_NAME_LENGTH = 64;
    private static final int MAX_PASSWORD_LENGTH = 128;
    private static final int MAX_ROLE_IDS = 1000;
    private static final int MAX_PAGE_SIZE = 200;
    private static final long MAX_PAGE_OFFSET = 10000L;
    private static final Pattern ID_PATTERN = Pattern.compile("^[1-9][0-9]*$");
    private static final Pattern NON_NEGATIVE_PATTERN = Pattern.compile("^[0-9]+$");

    private UserRequestParser() {
    }

    static long parseUserId(String userIdText) {
        if (userIdText == null || !ID_PATTERN.matcher(userIdText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(userIdText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static int requireVersion(Integer version) {
        if (version == null || version < 0) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return version;
    }

    static int parseVersionText(String versionText) {
        if (versionText == null || !NON_NEGATIVE_PATTERN.matcher(versionText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Integer.parseInt(versionText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static long parseRequiredDeptId(String deptIdText) {
        if (deptIdText == null || deptIdText.isBlank() || "0".equals(deptIdText.trim())) {
            throw new UserRuleException(UserError.DEPT_REQUIRED);
        }
        String trimmed = deptIdText.trim();
        if (!ID_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static Long parseOptionalDeptFilter(String deptIdText) {
        if (deptIdText == null || deptIdText.isBlank()) {
            return null;
        }
        String trimmed = deptIdText.trim();
        if (!ID_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static String normalizeFilter(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return trimmed;
    }

    static UserEnableStatus parseOptionalStatusFilter(String statusText) {
        if (statusText == null || statusText.isBlank()) {
            return null;
        }
        return parseStatus(statusText);
    }

    static UserEnableStatus parseRequiredStatus(String statusText) {
        if (statusText == null || statusText.isBlank()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parseStatus(statusText);
    }

    static UserEnableStatus parseStatus(String statusText) {
        Optional<UserEnableStatus> parsed = UserEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parsed.get();
    }

    static String validateLoginAccount(String loginAccount) {
        if (loginAccount == null || loginAccount.isBlank() || loginAccount.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return loginAccount;
    }

    static String validateRealName(String realName) {
        if (realName == null || realName.isBlank() || realName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return realName;
    }

    static String validateOptionalLoginAccount(String loginAccount) {
        if (loginAccount != null && loginAccount.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return loginAccount;
    }

    static String validatePassword(String password) {
        if (password == null || password.isEmpty() || password.length() > MAX_PASSWORD_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return password;
    }

    static List<Long> parseRoleIds(List<String> rawRoleIds, boolean required) {
        if (rawRoleIds == null) {
            if (required) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            return List.of();
        }
        if (rawRoleIds.size() > MAX_ROLE_IDS) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        Set<Long> distinct = new LinkedHashSet<>();
        for (String rawId : rawRoleIds) {
            if (rawId == null || !ID_PATTERN.matcher(rawId).matches()) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            try {
                distinct.add(Long.parseLong(rawId));
            } catch (NumberFormatException exception) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
        }
        return new ArrayList<>(distinct);
    }

    static int[] parsePaging(String pageNumText, String pageSizeText) {
        int pageNum = parseIntOrDefault(pageNumText, 1, 1, Integer.MAX_VALUE);
        int pageSize = parseIntOrDefault(pageSizeText, 20, 1, MAX_PAGE_SIZE);
        long offset = (long) (pageNum - 1) * pageSize;
        if (offset > MAX_PAGE_OFFSET) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return new int[] {pageNum, pageSize, (int) offset};
    }

    private static int parseIntOrDefault(String text, int defaultValue, int min, int max) {
        if (text == null || text.isBlank()) {
            return defaultValue;
        }
        String trimmed = text.trim();
        if (!NON_NEGATIVE_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            int value = Integer.parseInt(trimmed);
            if (value < min || value > max) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }
}
