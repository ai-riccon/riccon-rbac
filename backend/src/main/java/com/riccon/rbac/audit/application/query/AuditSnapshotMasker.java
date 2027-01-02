package com.riccon.rbac.audit.application.query;

import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.riccon.rbac.audit.domain.AuditMasker;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 审计快照脱敏转换器：对 JSON 文本内 loginAccount/operatorAccount 与 realName/targetName 递归脱敏，
 * 非 JSON 文本原样返回，不改变快照其他字段。
 */
@Component
public class AuditSnapshotMasker {

    private static final Set<String> ACCOUNT_KEYS = Set.of("loginAccount", "operatorAccount");
    private static final Set<String> NAME_KEYS = Set.of("realName", "targetName");

    private final ObjectMapper objectMapper;

    public AuditSnapshotMasker(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** 返回脱敏后的紧凑 JSON 文本；空值返回空串，解析失败保留原文。 */
    public String maskSnapshot(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(raw);
            if (root == null) {
                return raw;
            }
            return objectMapper.writeValueAsString(maskNode(root));
        } catch (RuntimeException exception) {
            // 非 JSON 文本原样展示，避免改变历史审计快照格式。
            return raw;
        }
    }

    private JsonNode maskNode(JsonNode node) {
        if (node == null) {
            return objectMapper.nullNode();
        }
        if (node.isObject()) {
            ObjectNode result = objectMapper.createObjectNode();
            for (Map.Entry<String, JsonNode> entry : ((ObjectNode) node).properties()) {
                result.set(entry.getKey(), maskChild(entry.getKey(), entry.getValue()));
            }
            return result;
        }
        if (node.isArray()) {
            ArrayNode result = objectMapper.createArrayNode();
            for (JsonNode child : node) {
                result.add(maskNode(child));
            }
            return result;
        }
        return node;
    }

    private JsonNode maskChild(String key, JsonNode value) {
        if (value != null && value.isString()) {
            if (ACCOUNT_KEYS.contains(key)) {
                return objectMapper.getNodeFactory().stringNode(AuditMasker.maskLoginAccount(value.asString()));
            }
            if (NAME_KEYS.contains(key)) {
                return objectMapper.getNodeFactory().stringNode(AuditMasker.maskRealName(value.asString()));
            }
        }
        return maskNode(value);
    }
}
