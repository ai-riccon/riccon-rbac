package com.riccon.rbac.platform.application;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.riccon.rbac.platform.config.PlatformProperties;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.platform.domain.IdempotencyRecord;
import com.riccon.rbac.platform.domain.IdempotencyRecordRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 幂等键记录服务：以接口标识与幂等键全局唯一，指纹包含认证用户标识与白名单业务字段，
 * 敏感字段不参与指纹也不保存明文；单实例同键请求串行执行，数据库唯一索引为最终防线。
 */
@Service
public class IdempotencyService {

    private static final Logger LOGGER = LoggerFactory.getLogger(IdempotencyService.class);
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long RECORD_RETENTION_HOURS = 24L;
    private static final int MAX_KEY_LENGTH = 64;
    private static final int MIN_KEY_LENGTH = 8;
    private static final int LOCK_STRIPES = 64;
    private static final int CLEANUP_BATCH_SIZE = 500;
    private static final String[] FORBIDDEN_KEY_TOKENS = {
        "password", "captcha", "token", "secret", "密码", "验证码", "令牌"
    };

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final PlatformProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;
    private final ReentrantLock[] locks = new ReentrantLock[LOCK_STRIPES];

    public IdempotencyService(
            IdempotencyRecordRepository idempotencyRecordRepository,
            PlatformProperties properties,
            ObjectMapper objectMapper,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        for (int index = 0; index < LOCK_STRIPES; index++) {
            locks[index] = new ReentrantLock();
        }
    }

    /**
     * 执行幂等写操作：同接口同键同用户同参数重放首次响应，参数或用户不一致返回 409/100006。
     *
     * @param interfaceCode 接口标识
     * @param idempotencyKey 调用方幂等键，长度 8 至 64
     * @param userId 认证上下文中的用户标识
     * @param requestPayload 业务请求载荷
     * @param responseType 首次响应快照反序列化类型
     * @param action 首次执行动作
     * @return 执行结果或重放结果
     */
    public <T> IdempotencyResult<T> execute(
            String interfaceCode,
            String idempotencyKey,
            long userId,
            Object requestPayload,
            Class<T> responseType,
            Supplier<T> action) {
        validateIdempotencyKey(idempotencyKey);
        String requestHash = computeRequestHash(interfaceCode, userId, requestPayload);
        // 单实例内按接口+幂等键分段加锁串行化，锁覆盖事务提交全过程；跨实例由唯一索引兜底并转为 409/100005。
        ReentrantLock lock = lockFor(interfaceCode, idempotencyKey);
        lock.lock();
        try {
            return transactionTemplate.execute(status ->
                    executeInTransaction(interfaceCode, idempotencyKey, requestHash, responseType, action));
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT, ApiErrorCode.COMMON_CONFLICT.getMessage(), exception);
        } finally {
            lock.unlock();
        }
    }

    private <T> IdempotencyResult<T> executeInTransaction(
            String interfaceCode,
            String idempotencyKey,
            String requestHash,
            Class<T> responseType,
            Supplier<T> action) {
        LocalDateTime now = LocalDateTime.now(clock);
        idempotencyRecordRepository.deleteExpiredByKey(interfaceCode, idempotencyKey, now);
        Optional<IdempotencyRecord> existing =
                idempotencyRecordRepository.find(interfaceCode, idempotencyKey);
        if (existing.isPresent() && existing.get().expireTime().isAfter(now)) {
            IdempotencyRecord record = existing.get();
            if (!record.requestHash().equals(requestHash)) {
                throw new BusinessException(ApiErrorCode.COMMON_IDEMPOTENCY_KEY_MISMATCH);
            }
            T replayData = objectMapper.readValue(record.responseSnapshot(), responseType);
            return new IdempotencyResult<>(replayData, true);
        }
        T result = action.get();
        String snapshot = objectMapper.writeValueAsString(sanitizeNode(objectMapper.valueToTree(result)));
        idempotencyRecordRepository.insert(new IdempotencyRecord(
                interfaceCode,
                idempotencyKey,
                requestHash,
                200,
                snapshot,
                now.plusHours(RECORD_RETENTION_HOURS)));
        return new IdempotencyResult<>(result, false);
    }

    /**
     * 定时分批物理清理超过 24 小时的幂等记录，每次最多清理 500 条并持续至无更多过期记录。
     */
    @Scheduled(fixedDelayString = "${riccon.platform.idempotency-cleanup-interval-ms:60000}")
    public void cleanupExpiredRecords() {
        LocalDateTime now = LocalDateTime.now(clock);
        int deleted = 0;
        int batch;
        do {
            batch = idempotencyRecordRepository.deleteExpiredBefore(now);
            deleted += batch;
        } while (batch >= CLEANUP_BATCH_SIZE);
        if (deleted > 0) {
            LOGGER.info("已物理清理过期幂等记录 count={}", deleted);
        }
    }

    private ReentrantLock lockFor(String interfaceCode, String idempotencyKey) {
        int index = Math.floorMod((interfaceCode + "\n" + idempotencyKey).hashCode(), LOCK_STRIPES);
        return locks[index];
    }

    private void validateIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() < MIN_KEY_LENGTH
                || idempotencyKey.length() > MAX_KEY_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private String computeRequestHash(String interfaceCode, long userId, Object requestPayload) {
        String sanitizedJson = serializeSanitizedPayload(requestPayload);
        String message = userId + "\n" + interfaceCode + "\n" + sanitizedJson;
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(
                    properties.getIdempotencyHmacSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] digest = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("幂等请求指纹计算失败", exception);
        }
    }

    private String serializeSanitizedPayload(Object requestPayload) {
        if (requestPayload == null) {
            return objectMapper.writeValueAsString(objectMapper.nullNode());
        }
        JsonNode root = objectMapper.valueToTree(requestPayload);
        JsonNode sanitized = sanitizeNode(root);
        return objectMapper.writeValueAsString(sanitized);
    }

    private JsonNode sanitizeNode(JsonNode node) {
        if (node == null) {
            return objectMapper.nullNode();
        }
        if (node.isObject()) {
            ObjectNode result = objectMapper.createObjectNode();
            for (Map.Entry<String, JsonNode> entry : ((ObjectNode) node).properties()) {
                if (!isForbiddenKey(entry.getKey())) {
                    result.set(entry.getKey(), sanitizeNode(entry.getValue()));
                }
            }
            return result;
        }
        if (node.isArray()) {
            ArrayNode result = objectMapper.createArrayNode();
            for (JsonNode child : node) {
                result.add(sanitizeNode(child));
            }
            return result;
        }
        return node;
    }

    private boolean isForbiddenKey(String key) {
        if (key == null) {
            return false;
        }
        String lower = key.toLowerCase();
        for (String token : FORBIDDEN_KEY_TOKENS) {
            if (lower.contains(token)) {
                return true;
            }
        }
        return false;
    }
}
