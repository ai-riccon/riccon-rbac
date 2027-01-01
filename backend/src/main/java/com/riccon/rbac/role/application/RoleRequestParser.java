package com.riccon.rbac.role.application;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.menu.api.MenuPermissionNode;
import com.riccon.rbac.menu.api.MenuQueryApi;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.domain.DataScopeType;
import com.riccon.rbac.role.domain.RoleEnableStatus;
import com.riccon.rbac.role.domain.RoleError;
import com.riccon.rbac.role.domain.RolePolicy;
import com.riccon.rbac.role.domain.RoleRuleException;

/**
 * 角色接口参数解析与基础格式校验助手：格式/长度非法统一抛出 100001，业务枚举非法按契约返回 130012 等。
 */
final class RoleRequestParser {

    private static final int MAX_ROLE_NAME_LENGTH = 64;
    private static final int MAX_ROLE_CODE_LENGTH = 64;
    private static final int MAX_REMARK_LENGTH = 500;
    private static final int MAX_MENU_IDS = 5000;
    private static final int MAX_DEPT_IDS = 2000;
    private static final int MAX_PAGE_SIZE = 200;
    private static final long MAX_PAGE_OFFSET = 10000L;
    private static final Pattern ID_PATTERN = Pattern.compile("^[1-9][0-9]*$");
    private static final Pattern VERSION_TEXT_PATTERN = Pattern.compile("^[0-9]+$");

    private RoleRequestParser() {
    }

    static long parseRoleId(String roleIdText) {
        if (roleIdText == null || !ID_PATTERN.matcher(roleIdText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(roleIdText);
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
        if (versionText == null || !VERSION_TEXT_PATTERN.matcher(versionText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Integer.parseInt(versionText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static String normalizeFilter(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() > maxLength) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return value;
    }

    static RoleEnableStatus parseOptionalStatusFilter(String statusText) {
        if (statusText == null || statusText.isBlank()) {
            return null;
        }
        return parseStatus(statusText);
    }

    static RoleEnableStatus parseCreateStatus(String statusText) {
        if (statusText == null) {
            return RoleEnableStatus.ENABLED;
        }
        return parseStatus(statusText);
    }

    static RoleEnableStatus parseStatus(String statusText) {
        Optional<RoleEnableStatus> parsed = RoleEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parsed.get();
    }

    static DataScopeType parseCreateDataScopeType(String typeText) {
        if (typeText == null) {
            return DataScopeType.SELF;
        }
        return parseDataScopeType(typeText);
    }

    static DataScopeType parseRequiredDataScopeType(String typeText) {
        if (typeText == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parseDataScopeType(typeText);
    }

    private static DataScopeType parseDataScopeType(String typeText) {
        Optional<DataScopeType> parsed = DataScopeType.parseLabel(typeText);
        if (parsed.isEmpty()) {
            throw new RoleRuleException(RoleError.DATA_SCOPE_INVALID);
        }
        return parsed.get();
    }

    static void validateRoleName(String roleName) {
        RolePolicy.requireRoleName(roleName);
        if (roleName.length() > MAX_ROLE_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static void validateRoleCode(String roleCode) {
        RolePolicy.requireRoleCode(roleCode);
        if (roleCode.length() > MAX_ROLE_CODE_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static String normalizeRemark(String remark) {
        if (remark == null) {
            return "";
        }
        if (remark.length() > MAX_REMARK_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return remark;
    }

    static List<Long> parseMenuIds(List<String> rawMenuIds, boolean required) {
        if (rawMenuIds == null) {
            if (required) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            return List.of();
        }
        if (rawMenuIds.size() > MAX_MENU_IDS) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parseIdList(rawMenuIds);
    }

    static List<Long> parseDeptIds(List<String> rawDeptIds) {
        if (rawDeptIds == null) {
            return List.of();
        }
        if (rawDeptIds.size() > MAX_DEPT_IDS) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parseIdList(rawDeptIds);
    }

    private static List<Long> parseIdList(List<String> rawIds) {
        Set<Long> ids = new java.util.TreeSet<>();
        for (String rawId : rawIds) {
            if (rawId == null || !ID_PATTERN.matcher(rawId).matches()) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
            try {
                ids.add(Long.parseLong(rawId));
            } catch (NumberFormatException exception) {
                throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
            }
        }
        return new ArrayList<>(ids);
    }

    static int[] parsePaging(Integer pageNumValue, Integer pageSizeValue) {
        int pageNum = pageNumValue == null ? 1 : pageNumValue;
        int pageSize = pageSizeValue == null ? 20 : pageSizeValue;
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        long offset = (long) (pageNum - 1) * pageSize;
        if (offset > MAX_PAGE_OFFSET) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return new int[] {pageNum, pageSize, (int) offset};
    }

    static List<Long> validateDeptSelection(
            DataScopeType dataScopeType, List<Long> deptIds, DeptQueryApi deptQueryApi) {
        RolePolicy.validateCustomDeptIds(dataScopeType, deptIds);
        if (dataScopeType != DataScopeType.CUSTOM) {
            return List.of();
        }
        for (Long deptId : deptIds) {
            if (!deptQueryApi.existsActive(deptId)) {
                throw new RoleRuleException(RoleError.CUSTOM_DEPT_NOT_FOUND);
            }
        }
        return deptIds;
    }

    static void validateAssignableMenus(List<Long> menuIds, MenuQueryApi menuQueryApi) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        List<MenuPermissionNode> nodes = menuQueryApi.findPermissionNodesByIds(menuIds);
        Set<Long> assignable = new HashSet<>();
        if (nodes != null) {
            for (MenuPermissionNode node : nodes) {
                if (node.effective()
                        && ("MENU".equals(node.menuType()) || "BUTTON".equals(node.menuType()))) {
                    assignable.add(node.menuId());
                }
            }
        }
        RolePolicy.validateAssignableMenus(menuIds, assignable);
    }
}
