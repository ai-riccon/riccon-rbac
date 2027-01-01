package com.riccon.rbac.user.api;

/**
 * IF-USER-09 系统初始化公开应用接口，供部署初始化任务受控调用，不暴露 HTTP。
 */
public interface SystemInitializationApi {

    /**
     * 幂等初始化：首次创建根部门、内置超级管理员角色、初始超级管理员账号与强制改密凭证并写标记；
     * 重复执行不新增或改写既有数据。
     *
     * @param command 初始化命令
     * @return 初始化结果
     */
    SystemInitResult initialize(SystemInitCommand command);
}
