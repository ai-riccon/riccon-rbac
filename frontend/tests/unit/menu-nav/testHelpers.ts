import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { flushPromises, mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { createMemoryHistory } from 'vue-router';

import App from '@/App.vue';
import type { MenuTreeNode } from '@/api/authz';
import { createAppRouter } from '@/router';
import { useAuthStore } from '@/stores/auth';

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
  return { code, message, data, traceId: 'trace-menu-nav' };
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

export function userRow(overrides: Record<string, unknown> = {}) {
  return {
    userId: '2',
    loginAccount: 'l***i',
    realName: '李*',
    deptId: '1',
    deptName: '根部门',
    roles: [],
    enableStatus: 'ENABLED',
    isInitialAdmin: false,
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    updateTime: '2027-01-01T10:00:00+08:00',
    ...overrides,
  };
}

export interface MenuNavState {
  menuEnabled: boolean;
}

export function effectivePermissions(state: MenuNavState): string[] {
  return state.menuEnabled ? ['sys:user:list', 'sys:user:create'] : [];
}

export function effectiveMenus(state: MenuNavState): MenuTreeNode[] {
  if (!state.menuEnabled) {
    return [];
  }
  return [
    menuNode({
      menuId: '1',
      menuName: '用户管理',
      permissionCode: 'sys:user:list',
      displayOrder: 1,
      children: [
        menuNode({
          menuId: '11',
          parentId: '1',
          menuName: '新增用户',
          menuType: 'BUTTON',
          permissionCode: 'sys:user:create',
          displayOrder: 1,
        }),
      ],
    }),
  ];
}

export function signIn() {
  useAuthStore().signIn({
    token: 'token-menu-nav',
    expiresAt: '2027-01-01T18:00:00+08:00',
    passwordChangeRequired: false,
    passwordExpired: false,
    user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
  });
}

export async function mountAppAt(path: string) {
  const pinia = createPinia();
  setActivePinia(pinia);
  signIn();
  const router = createAppRouter(createMemoryHistory());
  const wrapper = mount(App, { global: { plugins: [pinia, router] } });
  await router.push(path);
  await router.isReady();
  await flushPromises();
  await flushPromises();
  return { wrapper, router, pinia };
}

export interface MenuNavAdapterOptions {
  state?: MenuNavState;
  permissionCodes?: string[];
  menus?: MenuTreeNode[];
  menuTree?: MenuTreeNode[];
  users?: Record<string, unknown>[];
  menuStatusError?: boolean;
  calls?: AxiosRequestConfig[];
}

export function menuNavAdapter(options: MenuNavAdapterOptions = {}) {
  const state = options.state ?? { menuEnabled: true };
  const calls = options.calls;
  return async (config: AxiosRequestConfig) => {
    calls?.push(config);
    const method = (config.method ?? 'get').toLowerCase();
    const url = config.url ?? '';
    if (url === '/v1/authz/permissions') {
      return response(
        envelope(0, 'success', {
          permissionCodes: options.permissionCodes ?? effectivePermissions(state),
        }),
      );
    }
    if (url === '/v1/authz/menus') {
      return response(envelope(0, 'success', { menus: options.menus ?? effectiveMenus(state) }));
    }
    if (url === '/v1/menus' && method === 'get') {
      return response(envelope(0, 'success', { menus: options.menuTree ?? [] }));
    }
    if (/^\/v1\/menus\/[^/]+\/status$/.test(url) && method === 'put') {
      if (options.menuStatusError) {
        return response(envelope(100005, '资源状态冲突', null), 409);
      }
      const payload = (config.data ?? {}) as { enableStatus?: string; version?: number };
      const menuId = url.split('/')[3];
      return response(
        envelope(0, 'success', {
          menuId,
          enableStatus: payload.enableStatus ?? 'ENABLED',
          version: (payload.version ?? 0) + 1,
        }),
      );
    }
    if (url === '/v1/users' && method === 'get') {
      if (!state.menuEnabled) {
        return response(envelope(100003, '无操作权限', null), 403);
      }
      const users = options.users ?? [userRow()];
      return response(envelope(0, 'success', { total: users.length, list: users }));
    }
    return response(envelope(0, 'success', null));
  };
}
