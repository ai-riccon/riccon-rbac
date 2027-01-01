package com.riccon.rbac.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.riccon.rbac.user.api.SystemInitCommand;
import com.riccon.rbac.user.api.SystemInitResult;
import com.riccon.rbac.user.api.SystemInitializationApi;

@ExtendWith(OutputCaptureExtension.class)
class SystemInitializationRunnerTest {

    @Test
    void runInvokesInitializationApiAndDoesNotLogInitialPassword(CapturedOutput output) {
        SystemInitializationApi api = mock(SystemInitializationApi.class);
        SystemInitResult result = new SystemInitResult(1L, 2L, 3L, true);
        when(api.initialize(any(SystemInitCommand.class))).thenReturn(result);
        SystemInitializationRunner runner = new SystemInitializationRunner(
                api, "根部门", "init_admin", "初始管理员", "RunnerPass123");
        runner.run(mock(ApplicationArguments.class));
        verify(api).initialize(new SystemInitCommand("根部门", "init_admin", "初始管理员", "RunnerPass123"));
        assertThat(output.getAll()).contains("rootDeptId=1", "builtinRoleId=2", "adminUserId=3", "initialized=true");
        assertThat(output.getAll()).doesNotContain("RunnerPass123");
    }

    @Test
    void runFailsClosedWhenControlledAdminConfigurationMissing() {
        SystemInitializationApi api = mock(SystemInitializationApi.class);
        SystemInitializationRunner runner = new SystemInitializationRunner(
                api, "根部门", "", "初始管理员", "RunnerPass123");
        assertThatThrownBy(() -> runner.run(mock(ApplicationArguments.class)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("阻断启动");
        verify(api, never()).initialize(any());
    }
}
