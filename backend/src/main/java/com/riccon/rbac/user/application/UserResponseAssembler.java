package com.riccon.rbac.user.application;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.role.api.RoleAssignmentApi;
import com.riccon.rbac.role.api.RoleAssignmentInfo;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserFieldMasker;
import com.riccon.rbac.user.domain.UserRoleRepository;

/**
 * 用户视图装配：批量查询部门名称与角色摘要、默认脱敏并保持稳定顺序。
 */
@Component
public class UserResponseAssembler {

    private static final ZoneOffset ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final DeptQueryApi deptQueryApi;
    private final RoleAssignmentApi roleAssignmentApi;
    private final UserRoleRepository userRoleRepository;

    public UserResponseAssembler(
            DeptQueryApi deptQueryApi,
            RoleAssignmentApi roleAssignmentApi,
            UserRoleRepository userRoleRepository) {
        this.deptQueryApi = deptQueryApi;
        this.roleAssignmentApi = roleAssignmentApi;
        this.userRoleRepository = userRoleRepository;
    }

    public UserItemView assembleOne(UserAccount account) {
        return assembleList(List.of(account)).get(0);
    }

    public List<UserItemView> assembleList(List<UserAccount> accounts) {
        if (accounts == null || accounts.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = accounts.stream().map(UserAccount::id).toList();
        Map<Long, List<Long>> roleIdsByUser = userRoleRepository.findRoleIdsByUserIds(userIds);
        List<Long> deptIds = accounts.stream().map(UserAccount::deptId).distinct().toList();
        Map<Long, String> deptNames = deptQueryApi.findActiveDeptNames(deptIds);
        Map<Long, RoleAssignmentInfo> allRoles = new LinkedHashMap<>();
        List<Long> allRoleIds = roleIdsByUser.values().stream().flatMap(List::stream).distinct().toList();
        if (!allRoleIds.isEmpty()) {
            allRoles.putAll(roleAssignmentApi.findActiveRoles(allRoleIds));
        }
        List<UserItemView> result = new ArrayList<>();
        for (UserAccount account : accounts) {
            List<UserRoleRefView> roles = new ArrayList<>();
            List<Long> userRoleIds = roleIdsByUser.getOrDefault(account.id(), List.of());
            userRoleIds.stream().distinct().sorted().forEach(roleId -> {
                RoleAssignmentInfo info = allRoles.get(roleId);
                if (info != null) {
                    roles.add(new UserRoleRefView(String.valueOf(roleId), info.roleName()));
                }
            });
            result.add(new UserItemView(
                    String.valueOf(account.id()),
                    UserFieldMasker.maskLoginAccount(account.loginAccount()),
                    UserFieldMasker.maskRealName(account.realName()),
                    String.valueOf(account.deptId()),
                    deptNames.getOrDefault(account.deptId(), ""),
                    roles,
                    account.enableStatus().label(),
                    account.initialAdmin(),
                    account.version(),
                    formatTime(account.createTime()),
                    formatTime(account.updateTime())));
        }
        return result;
    }

    private String formatTime(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        return time.atOffset(ZONE_OFFSET).format(TIME_FORMATTER);
    }

    List<Long> rolesOf(long userId) {
        return userRoleRepository.findRoleIdsByUserId(userId);
    }
}
