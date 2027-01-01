package com.riccon.rbac.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.platform.domain.AuthContext;

/**
 * 会话上下文解析服务纯内存单元测试。
 */
class SessionContextServiceTest {

    private final SessionContextService service = new SessionContextService();

    @Test
    void returnsMaskedIdentityAndPasswordFlagsFromAuthContext() {
        AuthContext context = new AuthContext(10L, "zhangsan", "张三", 5L, "digest", true, true);

        SessionContextView view = service.getSessionContext(context);

        assertThat(view.userId()).isEqualTo("10");
        assertThat(view.loginAccount()).isEqualTo("z***n");
        assertThat(view.realName()).isEqualTo("张*");
        assertThat(view.deptId()).isEqualTo("5");
        assertThat(view.passwordChangeRequired()).isTrue();
        assertThat(view.passwordExpired()).isTrue();
    }

    @Test
    void masksShortLoginAccountCompletely() {
        AuthContext context = new AuthContext(11L, "ab", "李四", 1L, "digest", false, false);

        SessionContextView view = service.getSessionContext(context);

        assertThat(view.loginAccount()).isEqualTo("***");
        assertThat(view.realName()).isEqualTo("李*");
        assertThat(view.passwordChangeRequired()).isFalse();
        assertThat(view.passwordExpired()).isFalse();
    }
}
