import { describe, expect, it } from 'vitest';

import {
  buildForbiddenDescription,
  resolveReturnTarget,
} from '@/views/forbidden/forbiddenFormat';

describe('P12 无权限页纯函数', () => {
  it('返回目标优先使用本次会话最近可用站内路由，其次首个可见叶子菜单', () => {
    expect(resolveReturnTarget('/roles', '/users')).toBe('/roles');
    expect(resolveReturnTarget('', '/users')).toBe('/users');
    expect(resolveReturnTarget(null, '/users')).toBe('/users');
    expect(resolveReturnTarget('  ', ' /users ')).toBe('/users');
    expect(resolveReturnTarget(null, null)).toBeNull();
    expect(resolveReturnTarget('', '')).toBeNull();
  });

  it('说明文案按是否存在缺失权限标识拼接示例片段', () => {
    expect(buildForbiddenDescription('sys:user:list')).toBe(
      '当前账号缺少访问该页面所需的权限，例如 sys:user:list。如需访问，请联系管理员为你的角色授予对应权限。',
    );
    expect(buildForbiddenDescription(null)).toBe(
      '当前账号缺少访问该页面所需的权限。如需访问，请联系管理员为你的角色授予对应权限。',
    );
    expect(buildForbiddenDescription('   ')).toBe(
      '当前账号缺少访问该页面所需的权限。如需访问，请联系管理员为你的角色授予对应权限。',
    );
  });
});
