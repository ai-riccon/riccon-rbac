import type { AxiosRequestConfig } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  checkDataScope,
  checkPermission,
  getCurrentDataScope,
  getCurrentMenus,
  getCurrentPermissions,
  type MenuTreeNode,
} from '@/api/authz';
import { apiClient, SdlcApiError } from '@/api/http';
import { envelope, menuNode, response } from './testHelpers';

describe('授权接口模块 API-RBAC-003-09 至 13', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('查询权限标识集合与可见菜单树并解析嵌套节点字段', async () => {
    const calls: AxiosRequestConfig[] = [];
    const tree: MenuTreeNode[] = [
      menuNode({
        menuId: '10',
        menuName: '系统目录',
        menuType: 'DIRECTORY',
        permissionCode: null,
        children: [
          menuNode({
            menuId: '11',
            parentId: '10',
            menuName: '用户管理',
            children: [
              menuNode({
                menuId: '12',
                parentId: '11',
                menuName: '删除用户',
                menuType: 'BUTTON',
                permissionCode: 'sys:user:delete',
              }),
            ],
          }),
        ],
      }),
    ];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/authz/permissions') {
        return response(envelope(0, 'success', { permissionCodes: ['sys:user:list', 'sys:user:delete'] }));
      }
      return response(envelope(0, 'success', { menus: tree }));
    };

    const permissions = await getCurrentPermissions();
    const menus = await getCurrentMenus();

    expect(permissions.permissionCodes).toEqual(['sys:user:list', 'sys:user:delete']);
    expect(menus.menus[0].permissionCode).toBeNull();
    expect(menus.menus[0].children[0].children[0].menuType).toBe('BUTTON');
    expect(calls[0].method?.toLowerCase()).toBe('get');
    expect(calls[1].url).toBe('/v1/authz/menus');
  });

  it('查询数据范围、数据范围判定与单权限校验时按 camelCase 契约传参', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/authz/data-scope') {
        return response(envelope(0, 'success', { all: true, includeSelf: true, deptIds: [] }));
      }
      if (config.url === '/v1/authz/data-scope/check') {
        return response(envelope(0, 'success', { allowed: true }));
      }
      return response(envelope(0, 'success', { permissionCode: 'sys:user:list', allowed: true }));
    };

    await expect(getCurrentDataScope()).resolves.toEqual({ all: true, includeSelf: true, deptIds: [] });
    await expect(checkDataScope('900001', '900002')).resolves.toEqual({ allowed: true });
    await expect(checkPermission('sys:user:list')).resolves.toEqual({
      permissionCode: 'sys:user:list',
      allowed: true,
    });
    expect(calls[1].params).toEqual({ ownerDeptId: '900001', ownerUserId: '900002' });
    expect(calls[2].params).toEqual({ permissionCode: 'sys:user:list' });
  });

  it('响应字段不符合契约时按 100500 拒绝并保留 100003 拒绝错误码', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { permissionCodes: 'invalid' }));
    await expect(getCurrentPermissions()).rejects.toMatchObject({ code: 100500 });

    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    await expect(checkPermission('sys:user:delete')).rejects.toBeInstanceOf(SdlcApiError);
    await expect(checkPermission('sys:user:delete')).rejects.toMatchObject({
      code: 100003,
      httpStatus: 403,
    });
  });
});
