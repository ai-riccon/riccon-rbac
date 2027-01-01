import { z } from 'zod';

import { request } from '@/api/http';

export type MenuType = 'DIRECTORY' | 'MENU' | 'BUTTON';
export type EnableStatus = 'ENABLED' | 'DISABLED';

export interface MenuTreeNode {
  menuId: string;
  parentId: string;
  menuName: string;
  menuType: MenuType;
  permissionCode: string | null;
  displayOrder: number;
  enableStatus: EnableStatus;
  version: number;
  createTime: string;
  children: MenuTreeNode[];
}

export interface CurrentPermissions {
  permissionCodes: string[];
}

export interface CurrentMenus {
  menus: MenuTreeNode[];
}

export interface CurrentDataScope {
  all: boolean;
  includeSelf: boolean;
  deptIds: string[];
}

export interface DataScopeCheckResult {
  allowed: boolean;
}

export interface PermissionCheckResult {
  permissionCode: string;
  allowed: boolean;
}

const menuTypeSchema = z.enum(['DIRECTORY', 'MENU', 'BUTTON']);
const enableStatusSchema = z.enum(['ENABLED', 'DISABLED']);

export const menuNodeSchema: z.ZodType<MenuTreeNode> = z.lazy(() =>
  z.object({
    menuId: z.string().min(1),
    parentId: z.string().min(1),
    menuName: z.string(),
    menuType: menuTypeSchema,
    permissionCode: z.string().nullable(),
    displayOrder: z.number().int().positive(),
    enableStatus: enableStatusSchema,
    version: z.number().int().nonnegative(),
    createTime: z.string().min(1),
    children: z.array(menuNodeSchema),
  }),
);

export const currentPermissionsSchema = z.object({
  permissionCodes: z.array(z.string()),
});

export const currentMenusSchema = z.object({
  menus: z.array(menuNodeSchema),
});

export const currentDataScopeSchema = z.object({
  all: z.boolean(),
  includeSelf: z.boolean(),
  deptIds: z.array(z.string()),
});

export const dataScopeCheckResultSchema = z.object({
  allowed: z.boolean(),
});

export const permissionCheckResultSchema = z.object({
  permissionCode: z.string(),
  allowed: z.boolean(),
});

/**
 * 查询当前用户权限标识集合（API-RBAC-003-09 / IF-ROLE-09），每次实时请求服务端，不缓存授权结果。
 */
export function getCurrentPermissions(): Promise<CurrentPermissions> {
  return request<CurrentPermissions>(
    { method: 'get', url: '/v1/authz/permissions' },
    currentPermissionsSchema,
  );
}

/**
 * 查询当前用户可见菜单与按钮树（API-RBAC-003-13 / IF-ROLE-13），仅作管理端显示控制。
 */
export function getCurrentMenus(): Promise<CurrentMenus> {
  return request<CurrentMenus>(
    { method: 'get', url: '/v1/authz/menus' },
    currentMenusSchema,
  );
}

/**
 * 查询当前用户合并后的数据范围（API-RBAC-003-10 / IF-ROLE-10）。
 */
export function getCurrentDataScope(): Promise<CurrentDataScope> {
  return request<CurrentDataScope>(
    { method: 'get', url: '/v1/authz/data-scope' },
    currentDataScopeSchema,
  );
}

/**
 * 判定指定归属部门与归属用户的数据范围（API-RBAC-003-11 / IF-ROLE-11）。
 */
export function checkDataScope(ownerDeptId: string, ownerUserId: string): Promise<DataScopeCheckResult> {
  return request<DataScopeCheckResult>(
    {
      method: 'get',
      url: '/v1/authz/data-scope/check',
      params: { ownerDeptId, ownerUserId },
    },
    dataScopeCheckResultSchema,
  );
}

/**
 * 按权限标识实时校验当前用户权限（API-RBAC-003-12 / IF-ROLE-12），无权限时服务端返回 403/100003。
 */
export function checkPermission(permissionCode: string): Promise<PermissionCheckResult> {
  return request<PermissionCheckResult>(
    {
      method: 'get',
      url: '/v1/authz/permission-check',
      params: { permissionCode },
    },
    permissionCheckResultSchema,
  );
}
