import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import {
  createDictItem,
  createDictType,
  deleteDictItem,
  deleteDictType,
  getDictTypes,
  listDictItems,
  updateDictItem,
  updateDictType,
  type DictItemItem,
  type DictTypeItem,
} from '@/api/config-dict';
import { SdlcApiError } from '@/api/http';
import { useConfigDictStore } from '@/stores/config-dict';

vi.mock('@/api/config-dict', () => ({
  getDictTypes: vi.fn(),
  listDictItems: vi.fn(),
  createDictType: vi.fn(),
  updateDictType: vi.fn(),
  deleteDictType: vi.fn(),
  createDictItem: vi.fn(),
  updateDictItem: vi.fn(),
  deleteDictItem: vi.fn(),
  getEnabledDictItems: vi.fn(),
}));

const TYPE: DictTypeItem = {
  dictTypeId: '12',
  dictCode: 'user_status',
  dictName: '用户状态',
  enableStatus: 'ENABLED',
  remark: '',
  version: 0,
};

const ITEM: DictItemItem = {
  dictItemId: '21',
  dictTypeId: '12',
  itemValue: '1',
  itemLabel: '启用',
  displayOrder: 1,
  enableStatus: 'ENABLED',
  version: 0,
};

function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((res) => {
    resolve = res;
  });
  return { promise, resolve };
}

function businessError(code: number, message: string): SdlcApiError {
  return new SdlcApiError({ code, message, httpStatus: code === -1 ? 0 : 409, traceId: 'trace-dict' });
}

describe('字典管理 Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    vi.clearAllMocks();
  });

  it('加载字典类型按筛选分页查询并忽略乱序旧响应', async () => {
    const store = useConfigDictStore();
    const first = deferred<{ total: number; list: DictTypeItem[] }>();
    const second = deferred<{ total: number; list: DictTypeItem[] }>();
    vi.mocked(getDictTypes).mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise);

    store.setTypeFilters({ dictName: ' 用户 ', dictCode: ' user_status ', enableStatus: 'ENABLED' });
    const firstCall = store.loadDictTypes();
    store.setTypeFilters({ dictName: '', dictCode: '', enableStatus: 'DISABLED' });
    const secondCall = store.loadDictTypes();
    const disabledType = { ...TYPE, dictTypeId: '13', dictCode: 'dict_gender', dictName: '性别', enableStatus: 'DISABLED' as const };
    second.resolve({ total: 1, list: [disabledType] });
    await secondCall;
    first.resolve({ total: 2, list: [TYPE] });
    await firstCall;

    expect(getDictTypes).toHaveBeenNthCalledWith(1, {
      dictName: '用户',
      dictCode: 'user_status',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });
    expect(getDictTypes).toHaveBeenNthCalledWith(2, {
      enableStatus: 'DISABLED',
      pageNum: 1,
      pageSize: 20,
    });
    expect(store.typeList).toEqual([disabledType]);
    expect(store.typeTotal).toBe(1);
    expect(store.typeLoading).toBe(false);
    expect(store.typeInitializing).toBe(false);
  });

  it('选中类型清空字典项筛选回第一页并同时执行存在性查询与列表查询', async () => {
    const store = useConfigDictStore();
    store.itemFilters = { itemLabel: '旧标签', itemValue: '9' };
    store.itemPageNum = 3;
    vi.mocked(listDictItems).mockImplementation(async (typeId, query) => {
      if (query?.pageSize === 1) {
        return { total: 2, list: [ITEM] };
      }
      return { total: 2, list: [ITEM] };
    });

    await store.selectType(TYPE);

    expect(store.selectedTypeId).toBe('12');
    expect(store.selectedType).toEqual(TYPE);
    expect(store.itemFilters).toEqual({ itemLabel: '', itemValue: '' });
    expect(store.itemPageNum).toBe(1);
    expect(listDictItems).toHaveBeenCalledWith('12', { pageNum: 1, pageSize: 1 });
    expect(listDictItems).toHaveBeenCalledWith('12', { pageNum: 1, pageSize: 20 });
    expect(store.itemList).toEqual([ITEM]);
    expect(store.itemTotal).toBe(2);
    expect(store.existenceStatusById['12']).toBe('ready');
    expect(store.existenceTotalById['12']).toBe(2);

    store.setItemFilters({ itemLabel: ' 启用 ', itemValue: ' 1 ' });
    store.setItemPageSize(50);
    await store.loadDictItems();
    expect(listDictItems).toHaveBeenLastCalledWith('12', {
      itemLabel: '启用',
      itemValue: '1',
      pageNum: 1,
      pageSize: 50,
    });
  });

  it('存在性查询失败与字典项加载失败分别记录状态且保留选中类型', async () => {
    const store = useConfigDictStore();
    vi.mocked(listDictItems).mockImplementation(async (_typeId, query) => {
      if (query?.pageSize === 1) {
        throw businessError(100500, '系统内部错误');
      }
      throw businessError(100500, '系统内部错误');
    });

    await store.selectType(TYPE);

    expect(store.selectedType).toEqual(TYPE);
    expect(store.existenceStatusById['12']).toBe('error');
    expect(store.existenceTotalById['12']).toBeNull();
    expect(store.itemErrorCode).toBe(100500);
    expect(store.itemList).toEqual([]);
    expect(store.itemTotal).toBe(0);
    expect(store.itemLoading).toBe(false);
  });

  it('网络失败保留待重试写操作并在重试时复用同一幂等键', async () => {
    const store = useConfigDictStore();
    vi.mocked(createDictType)
      .mockRejectedValueOnce(businessError(-1, '网络异常，未能完成请求。请检查网络后重试。'))
      .mockResolvedValueOnce({ data: { dictTypeId: '9', version: 0 }, replay: false });

    await expect(store.createDictType({ dictCode: 'a_type', dictName: '类型A' })).rejects.toMatchObject({ code: -1 });
    const firstKey = vi.mocked(createDictType).mock.calls[0][1];
    expect(firstKey).toBeTruthy();
    expect(store.pendingWrite).not.toBeNull();
    expect(store.submitting).toBe(false);

    const retried = await store.retryPendingWrite();
    expect(retried.type).toBe('createDictType');
    expect(retried.result).toEqual({ data: { dictTypeId: '9', version: 0 }, replay: false });
    expect(vi.mocked(createDictType).mock.calls[1][1]).toBe(firstKey);
    expect(store.pendingWrite).toBeNull();
  });

  it('业务失败清除待重试写操作并覆盖类型/字典项写方法', async () => {
    const store = useConfigDictStore();
    vi.mocked(updateDictType).mockRejectedValueOnce(businessError(100005, '资源状态冲突'));
    await expect(store.updateDictType('12', {
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      version: 0,
    })).rejects.toMatchObject({ code: 100005 });
    expect(store.pendingWrite).toBeNull();

    vi.mocked(deleteDictType).mockResolvedValueOnce({ data: null, replay: false });
    vi.mocked(createDictItem).mockResolvedValueOnce({ data: { dictItemId: '21', version: 0 }, replay: false });
    vi.mocked(updateDictItem).mockResolvedValueOnce({ data: { dictItemId: '21', version: 1 }, replay: false });
    vi.mocked(deleteDictItem).mockResolvedValueOnce({ data: null, replay: false });
    await expect(store.deleteDictType('12', 1)).resolves.toEqual({ data: null, replay: false });
    await expect(store.createDictItem('12', { itemValue: '1', itemLabel: '启用', displayOrder: 1 }))
      .resolves.toMatchObject({ data: { dictItemId: '21' } });
    await expect(store.updateDictItem('21', {
      itemValue: '1', itemLabel: '已启用', displayOrder: 2, enableStatus: 'ENABLED', version: 0,
    })).resolves.toMatchObject({ data: { version: 1 } });
    await expect(store.deleteDictItem('21', 1)).resolves.toEqual({ data: null, replay: false });
    expect(store.submitting).toBe(false);
  });
});
