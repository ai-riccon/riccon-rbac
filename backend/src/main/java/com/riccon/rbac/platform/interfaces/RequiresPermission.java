package com.riccon.rbac.platform.interfaces;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 受保护接口所需权限标识声明；缺省未标注的受保护接口一律默认拒绝。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {

    /** 公开接口标识，仅用于登录与验证码等显式匿名入口。 */
    String PUBLIC = "PUBLIC";

    /** 已认证即可访问的接口标识，仅要求存在有效认证上下文。 */
    String AUTHENTICATED = "AUTHENTICATED";

    /**
     * 所需权限标识或 PUBLIC。
     */
    String value();
}
