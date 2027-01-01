package com.riccon.rbac.auth.application;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.api.PasswordPolicyApi;
import com.riccon.rbac.auth.domain.PasswordHasher;
import com.riccon.rbac.auth.domain.PasswordVerifier;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * IF-AUTH-10 密码复杂度校验与 BCrypt 散列/匹配实现：每次按当前安全策略校验长度与字符类别，不缓存策略。
 */
@Service
public class PasswordPolicyService implements PasswordPolicyApi {

    private final SecurityPolicyProvider securityPolicyProvider;
    private final PasswordHasher passwordHasher;
    private final PasswordVerifier passwordVerifier;

    public PasswordPolicyService(
            SecurityPolicyProvider securityPolicyProvider,
            PasswordHasher passwordHasher,
            PasswordVerifier passwordVerifier) {
        this.securityPolicyProvider = securityPolicyProvider;
        this.passwordHasher = passwordHasher;
        this.passwordVerifier = passwordVerifier;
    }

    @Override
    public void validatePassword(String rawPassword) {
        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        if (rawPassword == null) {
            throw new BusinessException(ApiErrorCode.AUTH_PASSWORD_TOO_SHORT);
        }
        int length = rawPassword.codePointCount(0, rawPassword.length());
        if (length < policy.passwordMinLength()) {
            throw new BusinessException(ApiErrorCode.AUTH_PASSWORD_TOO_SHORT);
        }
        if (length > policy.passwordMaxLength()) {
            throw new BusinessException(ApiErrorCode.AUTH_PASSWORD_TOO_LONG);
        }
        if (countCategories(rawPassword) < policy.passwordRequiredCategories()) {
            throw new BusinessException(ApiErrorCode.AUTH_PASSWORD_CATEGORY_INSUFFICIENT);
        }
    }

    @Override
    public String hashPassword(String rawPassword) {
        if (rawPassword == null) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return passwordHasher.encode(rawPassword);
    }

    @Override
    public boolean matchesPassword(String rawPassword, String passwordHash) {
        if (rawPassword == null || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        return passwordVerifier.matches(rawPassword, passwordHash);
    }

    private int countCategories(String rawPassword) {
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (int index = 0; index < rawPassword.length(); ) {
            int codePoint = rawPassword.codePointAt(index);
            index += Character.charCount(codePoint);
            if (Character.isUpperCase(codePoint) || Character.isTitleCase(codePoint)) {
                upper = true;
            } else if (Character.isLowerCase(codePoint)) {
                lower = true;
            } else if (Character.isDigit(codePoint)) {
                digit = true;
            } else if (!Character.isLetter(codePoint)
                    && !Character.isWhitespace(codePoint)
                    && !Character.isSpaceChar(codePoint)
                    && !Character.isISOControl(codePoint)
                    && Character.getType(codePoint) != Character.FORMAT) {
                special = true;
            }
        }
        int categories = 0;
        if (upper) {
            categories++;
        }
        if (lower) {
            categories++;
        }
        if (digit) {
            categories++;
        }
        if (special) {
            categories++;
        }
        return categories;
    }
}
