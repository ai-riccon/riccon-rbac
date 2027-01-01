import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useMenuStore } from '@/stores/menu';

function response(data: unknown, status: number, headers: Record<string, string> = {}): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-menu-store' };
}

function headerOf(config: AxiosRequestConfig, name: string): string | undefined {
  const headers = config.headers as unknown as Record<string, unknown> | undefined;
  if (!headers) {
    return undefined;
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === lower) {
      return value === undefined || value === null ? undefined : String(value);
    }
  }
  return undefined;
}

const TREE_PAYLOAD = {
  menus: [
    {
      menuId: '1',
      parentId: '0',
      menuName: '系统管理',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 1,
      enableStatus: 'ENABLED',
      version: 0,
      createTime: '2027-01-01T10:00:00+08:00',
      children: [
        {
          menuId: '2',
          parentId: '1',
          menuName: '菜单管理',
          menuType: 'MENU',
          permissionCode: 'sys:menu',
          displayOrder: 1,
          enableStatus: 'ENABLED',
          version: 0,
          createTime: '2027-01-01T10:01:00+08:00',
          children: [
            {
              menuId: '3',
              parentId: '2',
              menuName: '新增菜单',
              menuType: 'BUTTON',
              permissionCode: 'sys:menu:create',
              displayOrder: 1,
              enableStatus: 'ENABLED',
              version: 0,
              createTime: '2027-01-01T10:02:00+08:00',
              children: [],
            },
          ],
        },
      ],
    },
  ],
};

describe('菜单 Pinia store', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载菜单树成功后保存树、默认展开父节点并结束加载态', async () => {
    const store = useMenuStore();
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', TREE_PAYLOAD), 200);

    expect(store.initializing).toBe(true);
    const promise = store.loadTree();
    expect(store.initializing).toBe(false);
    expect(store.loading).toBe(true);
    await promise;

    expect(store.loading).toBe(false);
    expect(store.errorCode).toBeNull();
    expect(store.tree).toHaveLength(1);
    expect(store.tree[0].children[0].children[0].menuId).toBe('3');
    expect(store.expandedIds).toEqual(['1', '2']);
    expect(store.totalCount).toBe(3);
  });

  it('加载失败记录错误码与消息并清空树，403 标明无权限', async () => {
    const store = useMenuStore();
    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);

    await store.loadTree();

    expect(store.loading).toBe(false);
    expect(store.errorCode).toBe(100003);
    expect(store.errorMessage).toBe('无操作权限');
    expect(store.tree).toEqual([]);
    expect(store.isForbidden).toBe(true);
  });

  it('快速连续加载时早发晚到的旧响应不覆盖新结果', async () => {
    const store = useMenuStore();
    let resolveFirst: (value: AxiosResponse) => void = () => undefined;
    let resolveSecond: (value: AxiosResponse) => void = () => undefined;
    let callCount = 0;
    apiClient.defaults.adapter = () => {
      callCount += 1;
      if (callCount === 1) {
        return new Promise<AxiosResponse>((resolve) => {
          resolveFirst = resolve;
        });
      }
      return new Promise<AxiosResponse>((resolve) => {
        resolveSecond = resolve;
      });
    };

    const first = store.loadTree();
    const second = store.loadTree();
    resolveSecond(response(envelope(0, 'success', {
      menus: [{
        menuId: '9', parentId: '0', menuName: '新目录', menuType: 'DIRECTORY',
        permissionCode: null, displayOrder: 1, enableStatus: 'ENABLED', version: 0,
        createTime: '2027-01-01T10:00:00+08:00', children: [],
      }],
    }), 200));
    await second;
    expect(store.tree[0].menuId).toBe('9');
    resolveFirst(response(envelope(0, 'success', TREE_PAYLOAD), 200));
    await first;

    expect(store.tree[0].menuId).toBe('9');
    expect(store.loading).toBe(false);
  });

  it('支持搜索、类型与状态筛选、清除筛选、展开收起与展开祖先路径', async () => {
    const store = useMenuStore();
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', TREE_PAYLOAD), 200);
    await store.loadTree();

    store.setSearchKeyword(' 菜单 ');
    store.setTypeFilter('MENU');
    store.setStatusFilter('ENABLED');
    expect(store.searchKeyword).toBe(' 菜单 ');
    expect(store.typeFilter).toBe('MENU');
    expect(store.statusFilter).toBe('ENABLED');
    store.clearFilters();
    expect(store.searchKeyword).toBe('');
    expect(store.typeFilter).toBe('ALL');
    expect(store.statusFilter).toBe('ALL');
    store.toggleExpanded('2');
    expect(store.expandedIds).not.toContain('2');
    store.toggleExpanded('2');
    expect(store.expandedIds).toContain('2');
    store.expandedIds = [];
    store.expandAncestorsTo('3');
    expect(store.expandedIds).toEqual(expect.arrayContaining(['1', '2']));
    expect(store.findNode('3')?.menuName).toBe('新增菜单');
  });

  it('新增成功清理待处理写入并返回菜单标识与版本', async () => {
    const store = useMenuStore();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { menuId: '8', version: 0 }), 200);
    };

    const result = await store.createMenu({
      parentId: '0',
      menuName: '新目录',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 1,
      enableStatus: 'ENABLED',
    });

    expect(result).toEqual({ data: { menuId: '8', version: 0 }, replay: false });
    expect(store.pendingWrite).toBeNull();
    expect(store.submitting).toBe(false);
    expect(calls).toHaveLength(1);
    expect(headerOf(calls[0], 'Idempotency-Key')).toBeTruthy();
  });

  it('网络失败保留待处理写入，创建/编辑/启停/删除重试复用各自幂等键与请求体', async () => {
    const store = useMenuStore();
    const calls: AxiosRequestConfig[] = [];
    let failNext = true;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (failNext) {
        failNext = false;
        throw new Error('network down');
      }
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', { affectedRoleCount: 1 }), 200);
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { menuId: '2', enableStatus: 'DISABLED', version: 1 }), 200);
      }
      return response(envelope(0, 'success', { menuId: '2', version: 1 }), 200);
    };

    await expect(store.createMenu({
      parentId: '0', menuName: '新目录', menuType: 'DIRECTORY', permissionCode: null,
      displayOrder: 1, enableStatus: 'ENABLED',
    })).rejects.toMatchObject({ code: -1 });
    const createKey = headerOf(calls[0], 'Idempotency-Key');
    expect(store.pendingWrite?.type).toBe('create');
    expect(await store.retryPendingWrite()).toEqual({
      type: 'create',
      result: { data: { menuId: '2', version: 1 }, replay: false },
    });
    expect(headerOf(calls[1], 'Idempotency-Key')).toBe(createKey);
    expect(JSON.parse(String(calls[1].data))).toEqual(JSON.parse(String(calls[0].data)));

    failNext = true;
    await expect(store.updateMenu('2', {
      parentId: '0', menuName: '菜单改', menuType: 'MENU', permissionCode: 'sys:menu',
      displayOrder: 2, enableStatus: 'ENABLED', version: 0,
    })).rejects.toMatchObject({ code: -1 });
    const updateKey = headerOf(calls[2], 'Idempotency-Key');
    expect(await store.retryPendingWrite()).toEqual({
      type: 'update',
      result: { data: { menuId: '2', version: 1 }, replay: false },
    });
    expect(headerOf(calls[3], 'Idempotency-Key')).toBe(updateKey);
    expect(calls[3].url).toBe('/v1/menus/2');

    failNext = true;
    await expect(store.updateMenuStatus('2', { enableStatus: 'DISABLED', version: 1 }))
      .rejects.toMatchObject({ code: -1 });
    const statusKey = headerOf(calls[4], 'Idempotency-Key');
    expect(await store.retryPendingWrite()).toEqual({
      type: 'status',
      result: { data: { menuId: '2', enableStatus: 'DISABLED', version: 1 }, replay: false },
    });
    expect(headerOf(calls[5], 'Idempotency-Key')).toBe(statusKey);
    expect(calls[5].url).toBe('/v1/menus/2/status');

    failNext = true;
    await expect(store.deleteMenu('2', 1)).rejects.toMatchObject({ code: -1 });
    const deleteKey = headerOf(calls[6], 'Idempotency-Key');
    expect(await store.retryPendingWrite()).toEqual({
      type: 'delete',
      result: { data: { affectedRoleCount: 1 }, replay: false },
    });
    expect(headerOf(calls[7], 'Idempotency-Key')).toBe(deleteKey);
    expect(calls[7].params).toEqual({ version: 1 });
    expect(store.pendingWrite).toBeNull();
  });

  it('响应头幂等重放标记通过 store 透传给调用方', async () => {
    const store = useMenuStore();
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      const headers = { 'Idempotent-Replay': 'true' };
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', { affectedRoleCount: 0 }), 200, headers);
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { menuId: '2', enableStatus: 'ENABLED', version: 2 }), 200, headers);
      }
      return response(envelope(0, 'success', { menuId: '8', version: 0 }), 200, headers);
    };

    const created = await store.createMenu({
      parentId: '0', menuName: '新目录', menuType: 'DIRECTORY', permissionCode: null, displayOrder: 1,
    });
    const status = await store.updateMenuStatus('2', { enableStatus: 'ENABLED', version: 1 });
    const deleted = await store.deleteMenu('2', 1);

    expect(created.replay).toBe(true);
    expect(status.replay).toBe(true);
    expect(deleted.replay).toBe(true);
    expect(deleted.data).toEqual({ affectedRoleCount: 0 });
  });

  it('业务失败清理待处理写入且不保留重试键', async () => {
    const store = useMenuStore();
    apiClient.defaults.adapter = async () =>
      response(envelope(140003, '同级名称已存在', null), 409);

    await expect(store.createMenu({
      parentId: '0', menuName: '重复', menuType: 'MENU', permissionCode: 'sys:dup', displayOrder: 1,
    })).rejects.toMatchObject({ code: 140003 });
    expect(store.pendingWrite).toBeNull();
    expect(store.submitting).toBe(false);
    await expect(store.retryPendingWrite()).rejects.toThrow('没有待重试的菜单写操作');
  });
});
