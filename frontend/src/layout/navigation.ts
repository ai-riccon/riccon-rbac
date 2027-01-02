import type { MenuTreeNode } from '@/api/authz';
import { auditRoutes } from '@/router/modules/audit';
import { authSessionRoutes } from '@/router/modules/auth-session';
import { configDictRoutes } from '@/router/modules/config-dict';
import { configParamRoutes } from '@/router/modules/config-param';
import { deptRoutes } from '@/router/modules/dept';
import { menuRoutes } from '@/router/modules/menu';
import { roleRoutes } from '@/router/modules/role';
import { securityPolicyRoutes } from '@/router/modules/security-policy';
import { userRoutes } from '@/router/modules/user';
import type { RouteMeta, RouteRecordRaw } from 'vue-router';

export interface NavItem {
  key: string;
  label: string;
  routePath: string | null;
  children: NavItem[];
}

const ROUTE_GROUPS: RouteRecordRaw[][] = [
  userRoutes,
  roleRoutes,
  menuRoutes,
  deptRoutes,
  authSessionRoutes,
  securityPolicyRoutes,
  auditRoutes,
  configDictRoutes,
  configParamRoutes,
];

function normalizePath(path: string): string {
  return path.startsWith('/') ? path : `/${path}`;
}

function readMetaString(meta: RouteMeta | undefined, key: string): string {
  const value = meta?.[key];
  return typeof value === 'string' ? value.trim() : '';
}

function collectPermissionRoutes(): Map<string, string> {
  const routes = new Map<string, string>();
  for (const group of ROUTE_GROUPS) {
    for (const record of group) {
      if (typeof record.path !== 'string') {
        continue;
      }
      const permissionCode = readMetaString(record.meta, 'permissionCode');
      if (permissionCode.length > 0) {
        routes.set(permissionCode, normalizePath(record.path));
      }
    }
  }
  return routes;
}

function compareIds(left: string, right: string): number {
  const leftNumber = Number(left);
  const rightNumber = Number(right);
  if (Number.isFinite(leftNumber) && Number.isFinite(rightNumber)) {
    return leftNumber - rightNumber;
  }
  return left.localeCompare(right);
}

function compareMenuNodes(left: MenuTreeNode, right: MenuTreeNode): number {
  if (left.displayOrder !== right.displayOrder) {
    return left.displayOrder - right.displayOrder;
  }
  const timeCompare = left.createTime.localeCompare(right.createTime);
  if (timeCompare !== 0) {
    return timeCompare;
  }
  return compareIds(left.menuId, right.menuId);
}

/**
 * 对菜单节点按同级显示顺序、创建时间与节点标识升序排序并递归复制，不修改服务端响应对象。
 */
export function sortMenuNodes(nodes: MenuTreeNode[]): MenuTreeNode[] {
  return [...nodes]
    .sort(compareMenuNodes)
    .map((node) => ({ ...node, children: sortMenuNodes(node.children ?? []) }));
}

function buildNodes(
  menuNodes: MenuTreeNode[],
  permissionSet: Set<string>,
  routeByPermission: Map<string, string>,
): NavItem[] {
  const items: NavItem[] = [];
  for (const node of sortMenuNodes(menuNodes)) {
    if (node.enableStatus !== 'ENABLED' || node.menuType === 'BUTTON') {
      continue;
    }
    const childItems = buildNodes(node.children ?? [], permissionSet, routeByPermission);
    if (node.menuType === 'DIRECTORY') {
      if (childItems.length > 0) {
        items.push({ key: node.menuId, label: node.menuName, routePath: null, children: childItems });
      }
      continue;
    }
    const permissionCode = node.permissionCode?.trim() ?? '';
    const routePath = permissionCode ? routeByPermission.get(permissionCode) ?? null : null;
    if (routePath !== null && permissionSet.has(permissionCode)) {
      items.push({ key: node.menuId, label: node.menuName, routePath, children: childItems });
      continue;
    }
    if (childItems.length > 0) {
      items.push({ key: node.menuId, label: node.menuName, routePath: null, children: childItems });
    }
  }
  return items;
}

/**
 * 将可见菜单树投影为管理端导航：仅保留启用节点、可映射到管理端路由且有权限的菜单，
 * 跳过按钮节点与无可见后代的空目录，并保持同级稳定顺序。
 */
export function buildNavItems(menus: MenuTreeNode[], permissionCodes: string[]): NavItem[] {
  const permissionSet = new Set(permissionCodes);
  return buildNodes(menus, permissionSet, collectPermissionRoutes());
}

function findFirstLeaf(items: NavItem[]): string | null {
  for (const item of items) {
    if (item.routePath !== null) {
      return item.routePath;
    }
    const nested = findFirstLeaf(item.children);
    if (nested !== null) {
      return nested;
    }
  }
  return null;
}

/**
 * 计算当前用户第一个可见叶子菜单路由；无可见菜单时返回 null。
 */
export function firstVisibleLeafRoute(menus: MenuTreeNode[], permissionCodes: string[]): string | null {
  return findFirstLeaf(buildNavItems(menus, permissionCodes));
}

function findTrail(items: NavItem[], currentPath: string): NavItem[] {
  for (const item of items) {
    if (item.routePath === currentPath) {
      return [item];
    }
    const childTrail = findTrail(item.children, currentPath);
    if (childTrail.length > 0) {
      return [item, ...childTrail];
    }
  }
  return [];
}

/**
 * 生成顶栏面包屑：优先输出导航目录/菜单层级路径，未命中时回到路由标题。
 */
export function buildBreadcrumb(items: NavItem[], currentPath: string, fallbackTitle: string): string {
  const trail = findTrail(items, currentPath);
  if (trail.length > 0) {
    return ['Riccon RBAC', ...trail.map((item) => item.label)].join(' / ');
  }
  const title = fallbackTitle.trim().length > 0 ? fallbackTitle.trim() : '首页';
  return `Riccon RBAC / ${title}`;
}
