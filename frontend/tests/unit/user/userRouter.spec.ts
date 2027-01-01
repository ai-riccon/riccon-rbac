import { describe, expect, it } from 'vitest';

import { userRoutes } from '@/router/modules/user';

describe('P03 用户管理路由模块', () => {
  it('注册 /users 路由并声明登录与查询权限', () => {
    expect(userRoutes).toHaveLength(1);
    const route = userRoutes[0];
    expect(route.path).toBe('/users');
    expect(route.name).toBe('UserManagement');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '用户管理',
      permissionCode: 'sys:user:list',
    });
  });
});
