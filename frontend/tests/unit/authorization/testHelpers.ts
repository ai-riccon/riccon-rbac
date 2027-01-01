import type { AxiosRequestConfig, AxiosResponse } from 'axios';

import type { MenuTreeNode } from '@/api/authz';

export function response(
  data: unknown,
  status = 200,
  headers: Record<string, string> = {},
): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

export function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-authz' };
}

export function menuNode(overrides: Partial<MenuTreeNode> = {}): MenuTreeNode {
  return {
    menuId: '1',
    parentId: '0',
    menuName: '菜单',
    menuType: 'MENU',
    permissionCode: 'sys:user:list',
    displayOrder: 1,
    enableStatus: 'ENABLED',
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [],
    ...overrides,
  };
}

export function authzAdapter(options: {
  permissionCodes?: string[];
  menus?: MenuTreeNode[];
  users?: Record<string, unknown>[];
  calls?: AxiosRequestConfig[];
}) {
  const permissionCodes = options.permissionCodes ?? [];
  const menus = options.menus ?? [];
  const users = options.users ?? [];
  const calls = options.calls;
  return async (config: AxiosRequestConfig) => {
    calls?.push(config);
    if (config.url === '/v1/authz/permissions') {
      return response(envelope(0, 'success', { permissionCodes }), 200);
    }
    if (config.url === '/v1/authz/menus') {
      return response(envelope(0, 'success', { menus }), 200);
    }
    if (config.url === '/v1/users') {
      return response(envelope(0, 'success', { total: users.length, list: users }), 200);
    }
    if (config.url === '/v1/depts') {
      return response(envelope(0, 'success', { depts: [] }), 200);
    }
    if (config.url === '/v1/roles') {
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    }
    return response(envelope(0, 'success', null), 200);
  };
}
