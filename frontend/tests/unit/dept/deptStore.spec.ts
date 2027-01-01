import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useDeptStore } from '@/stores/dept';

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
  return { code, message, data, traceId: 'trace-dept-store' };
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
  depts: [
    {
      deptId: '1',
      parentId: '0',
      deptName: '根部门',
      displayOrder: 1,
      remark: '',
      isRoot: true,
      version: 0,
      createTime: '2027-01-01T10:00:00+08:00',
      children: [
        {
          deptId: '2',
          parentId: '1',
          deptName: '部门A',
          displayOrder: 1,
          remark: '',
          isRoot: false,
          version: 0,
          createTime: '2027-01-01T10:01:00+08:00',
          children: [
            {
              deptId: '3',
              parentId: '2',
              deptName: '部门A1',
              displayOrder: 1,
              remark: '',
              isRoot: false,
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

describe('部门 Pinia store', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载部门树成功后保存树、默认展开父节点并结束加载态', async () => {
    const store = useDeptStore();
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', TREE_PAYLOAD), 200);

    expect(store.initializing).toBe(true);
    const promise = store.loadTree();
    expect(store.initializing).toBe(false);
    expect(store.loading).toBe(true);
    await promise;

    expect(store.loading).toBe(false);
    expect(store.errorCode).toBeNull();
    expect(store.tree).toHaveLength(1);
    expect(store.tree[0].children[0].children[0].deptId).toBe('3');
    expect(store.expandedIds).toEqual(['1', '2']);
    expect(store.totalCount).toBe(3);
  });

  it('加载失败记录错误码与消息并清空树，403 标明无权限', async () => {
    const store = useDeptStore();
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
    const store = useDeptStore();
    let resolveFirst: (value: AxiosResponse) => void = () => undefined;
    let resolveSecond: (value: AxiosResponse) => void = () => undefined;
    let callCount = 0;
    apiClient.defaults.adapter = (config: AxiosRequestConfig) => {
      callCount += 1;
      if (callCount === 1) {
        return new Promise<AxiosResponse>((resolve) => {
          resolveFirst = resolve;
        });
      }
      void config;
      return new Promise<AxiosResponse>((resolve) => {
        resolveSecond = resolve;
      });
    };

    const first = store.loadTree();
    const second = store.loadTree();
    resolveSecond(response(envelope(0, 'success', {
      depts: [{
        deptId: '9',
        parentId: '0',
        deptName: '新根',
        displayOrder: 1,
        remark: '',
        isRoot: true,
        version: 0,
        createTime: '2027-01-01T10:00:00+08:00',
        children: [],
      }],
    }), 200));
    await second;
    expect(store.tree[0].deptId).toBe('9');
    resolveFirst(response(envelope(0, 'success', TREE_PAYLOAD), 200));
    await first;

    expect(store.tree[0].deptId).toBe('9');
    expect(store.loading).toBe(false);
  });

  it('支持关键搜索、展开收起与展开指定部门祖先路径', async () => {
    const store = useDeptStore();
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', TREE_PAYLOAD), 200);
    await store.loadTree();

    store.setSearchKeyword(' 部门A ');
    expect(store.searchKeyword).toBe(' 部门A ');
    store.toggleExpanded('2');
    expect(store.expandedIds).not.toContain('2');
    store.toggleExpanded('2');
    expect(store.expandedIds).toContain('2');
    store.expandedIds = [];
    store.expandAncestorsTo('3');
    expect(store.expandedIds).toEqual(expect.arrayContaining(['1', '2']));
  });

  it('新增成功清理待处理写入并返回部门标识与版本', async () => {
    const store = useDeptStore();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { deptId: '8', version: 0 }), 200);
    };

    const result = await store.createDept({
      parentId: '1',
      deptName: '新部门',
      displayOrder: 1,
      remark: '备注',
    });

    expect(result).toEqual({ data: { deptId: '8', version: 0 }, replay: false });
    expect(store.pendingWrite).toBeNull();
    expect(store.submitting).toBe(false);
    expect(calls).toHaveLength(1);
    expect(headerOf(calls[0], 'Idempotency-Key')).toBeTruthy();
    expect(JSON.parse(String(calls[0].data))).toEqual({
      parentId: '1',
      deptName: '新部门',
      displayOrder: 1,
      remark: '备注',
    });
  });

  it('网络失败保留待处理写入，重试复用同一幂等键与请求体', async () => {
    const store = useDeptStore();
    const calls: AxiosRequestConfig[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      attempt += 1;
      if (attempt === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', { deptId: '8', version: 0 }), 200);
    };
    const input = { parentId: '1', deptName: '新部门', displayOrder: 1, remark: '备注' };

    await expect(store.createDept(input)).rejects.toMatchObject({ code: -1 });
    expect(store.pendingWrite?.type).toBe('create');
    const firstKey = headerOf(calls[0], 'Idempotency-Key');
    expect(firstKey).toBeTruthy();

    const retried = await store.retryPendingWrite();

    expect(retried).toEqual({
      type: 'create',
      result: { data: { deptId: '8', version: 0 }, replay: false },
    });
    expect(calls).toHaveLength(2);
    expect(headerOf(calls[1], 'Idempotency-Key')).toBe(firstKey);
    expect(JSON.parse(String(calls[1].data))).toEqual(JSON.parse(String(calls[0].data)));
    expect(store.pendingWrite).toBeNull();
  });

  it('响应头幂等重放标记通过 store 透传给调用方', async () => {
    const store = useDeptStore();
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
      }
      return response(envelope(0, 'success', { deptId: '8', version: 0 }), 200, {
        'Idempotent-Replay': 'true',
      });
    };

    const created = await store.createDept({
      parentId: '1', deptName: '新部门', displayOrder: 1, remark: '',
    });
    const deleted = await store.deleteDept('8', 0);

    expect(created).toEqual({ data: { deptId: '8', version: 0 }, replay: true });
    expect(deleted).toEqual({ data: null, replay: true });
  });

  it('业务失败清理待处理写入且不保留重试键', async () => {
    const store = useDeptStore();
    apiClient.defaults.adapter = async () =>
      response(envelope(150001, '同级部门名称已存在', null), 409);

    await expect(store.createDept({
      parentId: '1',
      deptName: '部门A',
      displayOrder: 1,
      remark: '',
    })).rejects.toMatchObject({ code: 150001 });
    expect(store.pendingWrite).toBeNull();
    expect(store.submitting).toBe(false);
    await expect(store.retryPendingWrite()).rejects.toThrow('没有待重试的部门写操作');
  });

  it('编辑与删除网络失败后重试沿用各自幂等键与路径参数', async () => {
    const store = useDeptStore();
    const calls: AxiosRequestConfig[] = [];
    let failNext = true;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (failNext) {
        failNext = false;
        throw new Error('network down');
      }
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200);
      }
      return response(envelope(0, 'success', { deptId: '2', version: 1 }), 200);
    };

    await expect(store.updateDept('2', {
      parentId: '1',
      deptName: '部门A改',
      displayOrder: 2,
      remark: '',
      version: 0,
    })).rejects.toMatchObject({ code: -1 });
    const updateKey = headerOf(calls[0], 'Idempotency-Key');
    const updateRetry = await store.retryPendingWrite();
    expect(updateRetry).toEqual({
      type: 'update',
      result: { data: { deptId: '2', version: 1 }, replay: false },
    });
    expect(headerOf(calls[1], 'Idempotency-Key')).toBe(updateKey);
    expect(calls[1].url).toBe('/v1/depts/2');

    failNext = true;
    await expect(store.deleteDept('2', 1)).rejects.toMatchObject({ code: -1 });
    const deleteKey = headerOf(calls[2], 'Idempotency-Key');
    const deleteRetry = await store.retryPendingWrite();
    expect(deleteRetry).toEqual({ type: 'delete', result: { data: null, replay: false } });
    expect(headerOf(calls[3], 'Idempotency-Key')).toBe(deleteKey);
    expect(calls[3].url).toBe('/v1/depts/2');
    expect(calls[3].params).toEqual({ version: 1 });
    expect(store.pendingWrite).toBeNull();
  });
});
