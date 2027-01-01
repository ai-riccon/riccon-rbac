package com.riccon.rbac.menu.application;

import java.util.Optional;
import java.util.regex.Pattern;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.menu.domain.MenuEnableStatus;
import com.riccon.rbac.menu.domain.MenuType;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 菜单接口参数解析与基础格式校验助手：将文本请求参数转换为领域枚举/数值，非法格式统一抛出 100001。
 */
final class MenuRequestParser {

    private static final int MAX_MENU_NAME_LENGTH = 64;
    private static final int MAX_PERMISSION_CODE_LENGTH = 100;
    private static final Pattern PARENT_ID_PATTERN = Pattern.compile("^(0|[1-9][0-9]*)$");
    private static final Pattern MENU_ID_PATTERN = Pattern.compile("^[1-9][0-9]*$");
    private static final Pattern VERSION_TEXT_PATTERN = Pattern.compile("^[0-9]+$");

    private MenuRequestParser() {
    }

    static long parseParentId(String parentIdText) {
        if (parentIdText == null || !PARENT_ID_PATTERN.matcher(parentIdText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(parentIdText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static long parseMenuId(String menuIdText) {
        if (menuIdText == null || !MENU_ID_PATTERN.matcher(menuIdText).matches()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(menuIdText);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static MenuType parseMenuType(String menuTypeText) {
        Optional<MenuType> parsed = MenuType.parseLabel(menuTypeText);
        if (parsed.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parsed.get();
    }

    static MenuEnableStatus parseCreateStatus(String statusText) {
        if (statusText == null) {
            return MenuEnableStatus.ENABLED;
        }
        return parseStatus(statusText);
    }

    static MenuEnableStatus parseStatus(String statusText) {
        Optional<MenuEnableStatus> parsed = MenuEnableStatus.parseLabel(statusText);
        if (parsed.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return parsed.get();
    }

    static void validateMenuName(String menuName) {
        if (menuName == null || menuName.isBlank() || menuName.length() > MAX_MENU_NAME_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    static void validatePermissionCodeLength(String permissionCode) {
        if (permissionCode != null && permissionCode.length() > MAX_PERMISSION_CODE_LENGTH) {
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

    static int statusOperationType(MenuEnableStatus status) {
        return status == MenuEnableStatus.ENABLED
                ? AuditConstants.OPERATION_ENABLE
                : AuditConstants.OPERATION_DISABLE;
    }

    static int resolveStatusOperationType(String statusText) {
        Optional<MenuEnableStatus> parsed = MenuEnableStatus.parseLabel(statusText);
        return parsed.map(MenuRequestParser::statusOperationType).orElse(AuditConstants.OPERATION_UPDATE);
    }
}
