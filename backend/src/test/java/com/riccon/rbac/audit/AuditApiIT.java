package com.riccon.rbac.audit;

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * 审计模块接口集成测试入口：继承写入/查询/完整账号/导出/保留用例链，保持 Surefire 报告类名为 AuditApiIT。
 */
@ExtendWith(OutputCaptureExtension.class)
class AuditApiIT extends AbstractAuditRetentionIT {
}
