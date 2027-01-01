import { describe, expect, it } from 'vitest';

import {
  formatUtc8DateTime,
  isOffsetAllowed,
  mapForceOfflineError,
  mapOnlineSessionsLoadError,
  validateFilterLengths,
} from '@/views/sessions/sessionFormat';

describe('P07 会话展示与错误映射', () => {
  it('时间统一按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss', () => {
    expect(formatUtc8DateTime('2027-01-01T10:20:30+08:00')).toBe('2027-01-01 10:20:30');
    expect(formatUtc8DateTime('2027-01-01T02:20:30Z')).toBe('2027-01-01 10:20:30');
    expect(formatUtc8DateTime('not-a-time')).toBe('not-a-time');
    expect(formatUtc8DateTime('')).toBe('—');
  });

  it('筛选参数超过 64 字符返回字段错误', () => {
    const valid = validateFilterLengths('x'.repeat(64), 'y'.repeat(64));
    const invalid = validateFilterLengths('x'.repeat(65), 'y'.repeat(65));
    expect(valid).toEqual({});
    expect(invalid.loginAccountError).toContain('64');
    expect(invalid.sourceIpError).toContain('64');
  });

  it('偏移量 (pageNum-1)*pageSize 不超过 10000 才允许查询', () => {
    expect(isOffsetAllowed(501, 20)).toBe(true);
    expect(isOffsetAllowed(502, 20)).toBe(false);
    expect(isOffsetAllowed(101, 100)).toBe(true);
    expect(isOffsetAllowed(102, 100)).toBe(false);
    expect(isOffsetAllowed(0, 20)).toBe(false);
    expect(isOffsetAllowed(1, 0)).toBe(false);
    expect(isOffsetAllowed(1.5, 20)).toBe(false);
  });

  it('加载失败按 100007、100003、100001 与默认分支区分文案', () => {
    expect(mapOnlineSessionsLoadError(100007)).toBe(
      '在线会话加载失败：认证依赖暂时不可用，请稍后重试。',
    );
    expect(mapOnlineSessionsLoadError(100003)).toBe(
      '无权限访问。当前账号缺少在线会话查询权限（sys:session:list）。',
    );
    expect(mapOnlineSessionsLoadError(100001)).toBe(
      '分页偏移量超出上限，请缩小筛选范围或减少每页条数。',
    );
    expect(mapOnlineSessionsLoadError(100500)).toBe(
      '在线会话加载失败：无法获取活跃会话，请稍后重试；若持续失败请联系管理员。',
    );
    expect(mapOnlineSessionsLoadError(null)).toBe(
      '在线会话加载失败：无法获取活跃会话，请稍后重试；若持续失败请联系管理员。',
    );
  });

  it('强制下线失败按错误码映射专用文案', () => {
    expect(mapForceOfflineError(100004)).toBe('该用户已不在线，列表已刷新。');
    expect(mapForceOfflineError(100005)).toBe(
      '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请刷新列表确认最新状态，或稍后重试。',
    );
    expect(mapForceOfflineError(100006)).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(mapForceOfflineError(100007)).toBe('系统繁忙，请稍后重试。');
    expect(mapForceOfflineError(100500)).toBe('服务暂时不可用，请稍后重试；若持续出现请联系管理员。');
    expect(mapForceOfflineError(-1)).toBe('网络异常，未能完成请求。请检查网络后重试。');
    expect(mapForceOfflineError(999999)).toBe('强制下线失败，目标会话未变更。请稍后重试。');
  });
});
