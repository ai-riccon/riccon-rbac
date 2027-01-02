import { describe, expect, it } from 'vitest';

import {
  EVENT_TYPE_LABELS,
  MODULE_LABELS,
  OPERATION_LABELS,
  RESULT_LABELS,
  TARGET_LABELS,
  formatAuditTime,
  mapFullAccountError,
  mapQueryError,
  toIsoWithOffset,
  validateQueryTimeRange,
} from '@/views/audit/auditFormat';

describe('审计展示格式化与错误文案', () => {
  it('枚举显示中文标签', () => {
    expect(MODULE_LABELS.AUDIT).toBe('审计日志');
    expect(MODULE_LABELS.AUTH).toBe('认证与会话');
    expect(OPERATION_LABELS.VIEW_FULL_INFO).toBe('查看完整信息');
    expect(OPERATION_LABELS.EXPORT).toBe('导出');
    expect(TARGET_LABELS.AUDIT_LOG).toBe('审计日志');
    expect(EVENT_TYPE_LABELS.LOGIN_FAILURE).toBe('登录失败');
    expect(EVENT_TYPE_LABELS.FORCE_LOGOUT).toBe('强制下线');
    expect(RESULT_LABELS.SUCCESS).toBe('成功');
    expect(RESULT_LABELS.FAILURE).toBe('失败');
  });

  it('时间按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss 且请求转换为 +08:00 ISO', () => {
    expect(formatAuditTime('2026-12-02T00:00:00+08:00')).toBe('2026-12-02 00:00:00');
    expect(formatAuditTime('2026-12-01T16:30:00Z')).toBe('2026-12-02 00:30:00');
    expect(formatAuditTime('')).toBe('—');
    expect(toIsoWithOffset('2026-12-02T00:00')).toBe('2026-12-02T00:00:00+08:00');
    expect(toIsoWithOffset('2026-12-02T00:00:00')).toBe('2026-12-02T00:00:00+08:00');
    expect(toIsoWithOffset('')).toBeUndefined();
  });

  it('查询时间范围仅同时提供且结束不晚于开始时非法，单边允许', () => {
    expect(validateQueryTimeRange('', '')).toBeNull();
    expect(validateQueryTimeRange('2026-12-02T00:00', '')).toBeNull();
    expect(validateQueryTimeRange('', '2026-12-03T00:00')).toBeNull();
    expect(validateQueryTimeRange('2026-12-02T00:00', '2026-12-02T00:00'))
      .toBe('时间范围不合法：结束时间必须晚于开始时间。');
    expect(validateQueryTimeRange('2026-12-03T00:00', '2026-12-02T00:00'))
      .toBe('时间范围不合法：结束时间必须晚于开始时间。');
    expect(validateQueryTimeRange('2026-12-02T00:00', '2026-12-03T00:00')).toBeNull();
  });

  it('查询错误与完整账号错误映射契约文案', () => {
    expect(mapQueryError(170001, '')).toBe('时间范围不合法：结束时间必须晚于开始时间。');
    expect(mapQueryError(170002, '')).toBe('分页参数不合法或游标已失效，请回到第 1 页重新查询。');
    expect(mapQueryError(100001, '请求参数不合法')).toBe('请求参数不合法');
    expect(mapQueryError(-1, '网络异常')).toBe('网络异常');
    expect(mapFullAccountError(100002)).toBe('会话已过期或已失效，请重新登录。');
    expect(mapFullAccountError(100003)).toBe('无权限查看完整账号，本次尝试将记录失败操作审计。');
    expect(mapFullAccountError(100004)).toBe('未找到对应日志，可能已超出在线查询范围。');
    expect(mapFullAccountError(100008)).toBe('操作审计记录写入失败，未返回完整账号，请稍后重试。');
    expect(mapFullAccountError(-1)).toBe('网络异常，未能完成请求。请检查网络后重试。');
  });
});
