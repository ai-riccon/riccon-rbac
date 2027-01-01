import type { RouteComponent } from 'vue-router';
import { describe, expect, it } from 'vitest';

import { deptRoutes } from '@/router/modules/dept';

describe('部门管理路由模块', () => {
  it('提供 /depts 路由并声明认证、标题与 sys:dept:list 权限元数据', async () => {
    expect(deptRoutes).toHaveLength(1);
    const route = deptRoutes[0];
    expect(route.path).toBe('/depts');
    expect(route.name).toBe('DeptManagement');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '部门管理',
      permissionCode: 'sys:dept:list',
    });
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });
});
