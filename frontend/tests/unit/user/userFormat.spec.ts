import { describe, expect, it } from 'vitest';

import {
  USER_READONLY_BANNER,
  mapUserLoadError,
  mapUserWriteError,
  userErrorMessage,
  userStatusLabel,
} from '@/views/user/userFormat';

describe('用户管理格式化与错误映射', () => {
  it('映射状态、列表错误与 403 文案', () => {
    expect(userStatusLabel('ENABLED')).toBe('启用');
    expect(userStatusLabel('DISABLED')).toBe('停用');
    expect(mapUserLoadError(100003)).toContain('sys:user:list');
    expect(mapUserLoadError(100007)).toContain('稍后重试');
    expect(mapUserLoadError(null)).toBe('');
    expect(USER_READONLY_BANNER).toContain('只读模式');
  });

  it('映射业务错误码为字段与页内提示', () => {
    expect(userErrorMessage(120001)).toBe('登录账号已存在，请更换后重试。');
    expect(userErrorMessage(120006)).toBe('请选择归属部门。');
    expect(userErrorMessage(120007)).toBe('归属部门不存在，请重新选择。');
    expect(userErrorMessage(120008)).toBe('角色已停用，不可分配。');
    expect(userErrorMessage(120009)).toBe('角色不存在，请重新选择。');
    expect(mapUserWriteError(100005, { hasVersion: false }).message).toContain('本次操作结果未确认');
    expect(mapUserWriteError(100005, { hasVersion: true }).message).toContain('请刷新数据后重试');
    expect(mapUserWriteError(100006, {}).message).toContain('请求参数与上次提交不一致');
  });
});
