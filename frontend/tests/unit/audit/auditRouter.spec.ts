import { describe, expect, it } from 'vitest';

import { menuNode } from '../authorization/testHelpers';
import { buildNavItems, firstVisibleLeafRoute } from '@/layout/navigation';
import { routes } from '@/router';
import { auditRoutes } from '@/router/modules/audit';

describe('P11 审计日志路由与导航映射', () => {
  it('auditRoutes 声明 /audit 懒加载路由与查询权限', () => {
    expect(auditRoutes).toHaveLength(1);
    const route = auditRoutes[0];
    expect(route.path).toBe('/audit');
    expect(route.name).toBe('AuditLog');
    expect(typeof route.component).toBe('function');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '审计日志',
      permissionCode: 'sys:audit:query',
    });
  });

  it('管理端路由挂载 auditRoutes', () => {
    const layout = routes.find((route) => route.path === '/');
    expect(layout?.children?.some((child) => child.path === '/audit' && child.name === 'AuditLog')).toBe(true);
  });

  it('navigation 将 sys:audit:query 映射到 /audit 并参与首个可见叶子计算', () => {
    const menus = [
      menuNode({
        menuId: '90',
        menuName: '审计日志',
        permissionCode: 'sys:audit:query',
        displayOrder: 1,
      }),
    ];
    const items = buildNavItems(menus, ['sys:audit:query']);
    expect(items).toHaveLength(1);
    expect(items[0]).toMatchObject({ label: '审计日志', routePath: '/audit' });
    expect(firstVisibleLeafRoute(menus, ['sys:audit:query'])).toBe('/audit');
    expect(buildNavItems(menus, [])).toEqual([]);
  });
});
