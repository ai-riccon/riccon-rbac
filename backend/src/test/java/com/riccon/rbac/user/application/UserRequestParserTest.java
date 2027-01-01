package com.riccon.rbac.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserError;
import com.riccon.rbac.user.domain.UserRuleException;

class UserRequestParserTest {

    @Test
    void parsesPagingDefaultsAndRejectsOffsetOverLimit() {
        assertThat(UserRequestParser.parsePaging(null, null)).containsExactly(1, 20, 0);
        assertThat(UserRequestParser.parsePaging("2", "50")).containsExactly(2, 50, 50);
        assertThatThrownBy(() -> UserRequestParser.parsePaging("0", "20"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> UserRequestParser.parsePaging("1", "201"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> UserRequestParser.parsePaging("502", "20"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void parsesRoleIdsDedupeAndCountsRawLimit() {
        assertThat(UserRequestParser.parseRoleIds(List.of("3", "2", "3"), false))
                .containsExactly(3L, 2L);
        assertThatThrownBy(() -> UserRequestParser.parseRoleIds(null, true))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> UserRequestParser.parseRoleIds(List.of("0"), false))
                .isInstanceOf(BusinessException.class);
        List<String> over = java.util.stream.IntStream.rangeClosed(1, 1001)
                .mapToObj(String::valueOf).toList();
        assertThatThrownBy(() -> UserRequestParser.parseRoleIds(over, false))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void validatesDeptAndStatusInputs() {
        assertThat(UserRequestParser.parseRequiredDeptId(" 12 ")).isEqualTo(12L);
        assertThatThrownBy(() -> UserRequestParser.parseRequiredDeptId(null))
                .isInstanceOf(UserRuleException.class)
                .matches(error -> ((UserRuleException) error).getError() == UserError.DEPT_REQUIRED);
        assertThatThrownBy(() -> UserRequestParser.parseRequiredDeptId("0"))
                .isInstanceOf(UserRuleException.class);
        assertThat(UserRequestParser.parseOptionalStatusFilter("ENABLED")).isEqualTo(UserEnableStatus.ENABLED);
        assertThat(UserRequestParser.parseOptionalStatusFilter(" ")).isNull();
        assertThatThrownBy(() -> UserRequestParser.parseOptionalStatusFilter("OTHER"))
                .isInstanceOf(BusinessException.class);
    }
}
