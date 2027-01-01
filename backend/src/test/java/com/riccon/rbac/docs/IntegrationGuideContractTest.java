package com.riccon.rbac.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 其它项目接入规范与初始化说明文档契约测试（TC-ROLE-02-019，AC-ROLE-02-18）。
 */
class IntegrationGuideContractTest {

    private static final String GUIDE_REL = "docs/operations/rbac-integration-guide.md";

    @Tag("AC-ROLE-02-18")
    @Test
    void integrationGuideCoversFiveScenarios() throws IOException {
        Path guide = locateRepoRoot().resolve(GUIDE_REL);
        assertThat(guide).exists();
        String text = Files.readString(guide, StandardCharsets.UTF_8);

        assertFiveScenarios(text);
        assertApiAndIfMappings(text);
        assertInitializationGuide(text);
        assertAdr0008CompensationControls(text);
        assertNoPlaintextSecrets(text);
    }

    private void assertFiveScenarios(String text) {
        assertThat(text).contains("登录认证", "权限校验", "菜单与按钮控制", "数据范围判定", "系统参数读取");
        assertThat(text).contains(
                "IF-AUTH-01", "IF-AUTH-02", "IF-AUTH-03", "IF-AUTH-09",
                "IF-ROLE-09", "IF-ROLE-10", "IF-ROLE-11", "IF-ROLE-12", "IF-ROLE-13",
                "IF-CONFIG-10", "IF-CONFIG-17");
    }

    private void assertApiAndIfMappings(String text) {
        assertThat(text).contains(
                "API-RBAC-001-01", "API-RBAC-001-02", "API-RBAC-001-03", "API-RBAC-001-09",
                "API-RBAC-003-09", "API-RBAC-003-10", "API-RBAC-003-11",
                "API-RBAC-003-12", "API-RBAC-003-13",
                "API-RBAC-006-10", "API-RBAC-006-17");
        assertThat(text).contains(
                "GET /v1/authz/permissions", "GET /v1/authz/data-scope",
                "GET /v1/authz/data-scope/check", "GET /v1/authz/permission-check",
                "GET /v1/authz/menus", "GET /v1/dictionaries/{dictTypeCode}/items",
                "GET /v1/params/by-code/{paramCode}", "GET /v1/auth/session");
        assertThat(text).contains("100002", "100003", "110006", "110007", "100007", "100500", "160013");
    }

    private void assertInitializationGuide(String text) {
        assertThat(text).contains(
                "根部门", "内置超级管理员角色", "初始超级管理员账号", "is_builtin", "is_initial_admin",
                "IF-USER-09", "user_init_marker", "幂等", "首次登录", "必须修改密码");
        assertThat(text).contains("部署密钥", "不得写入日志", "不得写入文档");
    }

    private void assertAdr0008CompensationControls(String text) {
        assertThat(text).contains(
                "ADR-0008", "接入方清单", "来源地址白名单", "CORS 来源白名单", "禁止通配",
                "可调用接口范围", "Authorization", "Bearer", "仅内存", "不得写入浏览器持久存储",
                "不得写入 URL", "不得写入日志", "异常调用", "越权", "上报", "告警", "企业内网");
        assertThat(text).contains("服务身份", "用户令牌");
    }

    private void assertNoPlaintextSecrets(String text) {
        assertThat(text).doesNotContain("-----BEGIN PRIVATE KEY-----", "-----BEGIN RSA PRIVATE KEY-----");
        assertThat(text).doesNotContainPattern("(?i)(初始密码|initialPassword)\\s*[:=：]\\s*[A-Za-z0-9@#$%^&*]{6,}");
        assertThat(text).doesNotContainPattern("(?i)(password|secret)\\s*[:=]\\s*['\"]?[A-Za-z0-9@#$%^&*]{8,}");
    }

    private Path locateRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve(GUIDE_REL))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录或接入规范文档");
    }
}
