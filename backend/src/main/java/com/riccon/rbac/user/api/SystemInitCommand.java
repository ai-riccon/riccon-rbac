package com.riccon.rbac.user.api;

/**
 * 系统初始化命令（部署受控密钥注入初始超级管理员账号与初始密码）。
 */
public record SystemInitCommand(
        String rootDeptName,
        String adminLoginAccount,
        String adminRealName,
        String initialPassword) {
}
