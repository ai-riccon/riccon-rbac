package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.domain.AccountMasker;
import com.riccon.rbac.auth.domain.ActiveSessionStore;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SessionCacheValue;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 在线会话列表查询服务：以 Redis 活跃会话索引为数据来源，支持原始账号包含与来源地址精确筛选、稳定排序与分页。
 */
@Service
public class OnlineSessionService {

    private static final int MAX_FILTER_LENGTH = 64;
    private static final int DEFAULT_PAGE_NUM = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 200;
    private static final long MAX_OFFSET = 10_000L;
    private static final long MILLIS_PER_MINUTE = 60_000L;
    private static final int ZONE_OFFSET_HOURS = 8;

    private final ActiveSessionStore activeSessionStore;
    private final UserQueryApi userQueryApi;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final Clock clock;

    public OnlineSessionService(
            ActiveSessionStore activeSessionStore,
            UserQueryApi userQueryApi,
            SecurityPolicyProvider securityPolicyProvider,
            Clock clock) {
        this.activeSessionStore = activeSessionStore;
        this.userQueryApi = userQueryApi;
        this.securityPolicyProvider = securityPolicyProvider;
        this.clock = clock;
    }

    /**
     * 查询在线会话分页列表，参数非法抛出 100001，Redis 不可用时由活跃会话存储抛出 100007。
     */
    public OnlineSessionPageView listOnlineSessions(
            String loginAccountFilter,
            String sourceIpFilter,
            Integer pageNumInput,
            Integer pageSizeInput) {
        String accountFilter = normalizeFilter(loginAccountFilter);
        String ipFilter = normalizeFilter(sourceIpFilter);
        int pageNum = pageNumInput == null ? DEFAULT_PAGE_NUM : pageNumInput;
        int pageSize = pageSizeInput == null ? DEFAULT_PAGE_SIZE : pageSizeInput;
        validatePaging(pageNum, pageSize);
        long offset = (long) (pageNum - 1) * pageSize;

        SecurityPolicy policy = securityPolicyProvider.currentPolicy();
        long nowMillis = clock.millis();
        long idleMillis = policy.sessionIdleMinutes() * MILLIS_PER_MINUTE;
        Map<String, SessionCacheValue> activeIndex = activeSessionStore.findAll();
        Map<Long, Optional<UserAccessInfo>> userCache = new HashMap<>();
        List<OnlineSessionCandidate> candidates = new ArrayList<>();
        for (SessionCacheValue value : activeIndex.values()) {
            if (!isSessionActive(value, nowMillis, idleMillis)) {
                continue;
            }
            Optional<UserAccessInfo> userOptional = userCache.computeIfAbsent(
                    value.userId(), userQueryApi::findAccessByUserId);
            if (userOptional.isEmpty() || !userOptional.get().isEnabled()) {
                continue;
            }
            UserAccessInfo user = userOptional.get();
            if (accountFilter != null && !user.loginAccount().contains(accountFilter)) {
                continue;
            }
            if (ipFilter != null && !ipFilter.equals(value.sourceIp())) {
                continue;
            }
            candidates.add(new OnlineSessionCandidate(
                    user.userId(),
                    user.loginAccount(),
                    value.loginTimeMillis(),
                    value.lastActiveTimeMillis(),
                    value.sourceIp()));
        }
        candidates.sort(Comparator.comparingLong(OnlineSessionCandidate::loginTimeMillis)
                .reversed()
                .thenComparingLong(OnlineSessionCandidate::userId));
        int total = candidates.size();
        int fromIndex = (int) Math.min(total, offset);
        int toIndex = Math.min(total, fromIndex + pageSize);
        List<OnlineSessionItemView> items = new ArrayList<>();
        for (OnlineSessionCandidate candidate : candidates.subList(fromIndex, toIndex)) {
            items.add(new OnlineSessionItemView(
                    String.valueOf(candidate.userId()),
                    AccountMasker.maskLoginAccount(candidate.loginAccount()),
                    formatTime(candidate.loginTimeMillis()),
                    formatTime(candidate.lastActiveTimeMillis()),
                    candidate.sourceIp()));
        }
        return new OnlineSessionPageView(total, items);
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_FILTER_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        return trimmed;
    }

    private void validatePaging(int pageNum, int pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        if ((long) (pageNum - 1) * pageSize > MAX_OFFSET) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private boolean isSessionActive(SessionCacheValue value, long nowMillis, long idleMillis) {
        if (nowMillis >= value.absoluteExpireMillis()) {
            return false;
        }
        return nowMillis - value.lastActiveTimeMillis() < idleMillis;
    }

    private String formatTime(long epochMillis) {
        OffsetDateTime time = OffsetDateTime.ofInstant(
                Instant.ofEpochMilli(epochMillis), ZoneOffset.ofHours(ZONE_OFFSET_HOURS));
        return time.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    private record OnlineSessionCandidate(
            long userId,
            String loginAccount,
            long loginTimeMillis,
            long lastActiveTimeMillis,
            String sourceIp) {
    }
}
