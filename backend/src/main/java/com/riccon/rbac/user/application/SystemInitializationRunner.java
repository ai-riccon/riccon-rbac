package com.riccon.rbac.user.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.riccon.rbac.user.api.SystemInitCommand;
import com.riccon.rbac.user.api.SystemInitializationApi;
import com.riccon.rbac.user.api.SystemInitResult;

/**
 * IF-USER-09 受控部署初始化入口：仅当显式开启 riccon.user.system-initialization.enabled=true 时执行，
 * 初始密码通过部署环境变量/受控配置注入，不记录密码明文。
 */
@Component
@ConditionalOnProperty(name = "riccon.user.system-initialization.enabled", havingValue = "true")
public class SystemInitializationRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(SystemInitializationRunner.class);

    private final SystemInitializationApi systemInitializationApi;
    private final String rootDeptName;
    private final String adminLoginAccount;
    private final String adminRealName;
    private final String initialPassword;

    public SystemInitializationRunner(
            SystemInitializationApi systemInitializationApi,
            @Value("${riccon.user.system-initialization.root-dept-name:}") String rootDeptName,
            @Value("${riccon.user.system-initialization.admin-login-account:}") String adminLoginAccount,
            @Value("${riccon.user.system-initialization.admin-real-name:}") String adminRealName,
            @Value("${riccon.user.system-initialization.admin-initial-password:}") String initialPassword) {
        this.systemInitializationApi = systemInitializationApi;
        this.rootDeptName = rootDeptName;
        this.adminLoginAccount = adminLoginAccount;
        this.adminRealName = adminRealName;
        this.initialPassword = initialPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminLoginAccount == null || adminLoginAccount.isBlank()
                || adminRealName == null || adminRealName.isBlank()
                || initialPassword == null || initialPassword.isEmpty()) {
            throw new IllegalStateException("系统初始化已启用但缺少受控管理员账号/姓名/初始密码配置，阻断启动");
        }
        SystemInitResult result = systemInitializationApi.initialize(new SystemInitCommand(
                rootDeptName, adminLoginAccount, adminRealName, initialPassword));
        LOGGER.info(
                "系统初始化完成 rootDeptId={} builtinRoleId={} adminUserId={} initialized={}",
                result.rootDeptId(), result.builtinRoleId(), result.adminUserId(), result.initialized());
    }
}
