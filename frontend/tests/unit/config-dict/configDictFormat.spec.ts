import { describe, expect, it } from 'vitest';

import {
  DICT_DELETE_DISABLED_HAS_ITEMS,
  DICT_DELETE_DISABLED_UNKNOWN,
  DICT_FORBIDDEN_MESSAGE,
  DICT_ITEM_LOAD_FAILED_MESSAGE,
  DICT_PAGING_OFFSET_MESSAGE,
  buildDeleteTypeDisabledReason,
  enableStatusLabel,
  isPagingOffsetOverLimit,
  mapDictTypeLoadError,
  mapDictWriteError,
  resolveDictFieldError,
  toCreateDictItemRequest,
  toCreateDictTypeRequest,
  toUpdateDictItemRequest,
  toUpdateDictTypeRequest,
  validateDictItemForm,
  validateDictTypeForm,
  validateItemFilterValues,
} from '@/views/config/dict/configDictFormat';

describe('字典管理格式化与校验', () => {
  it('映射加载错误、状态标签与分页偏移上限', () => {
    expect(mapDictTypeLoadError(100003)).toBe(DICT_FORBIDDEN_MESSAGE);
    expect(mapDictTypeLoadError(100500)).toContain('字典类型加载失败');
    expect(enableStatusLabel('ENABLED')).toBe('启用');
    expect(enableStatusLabel('DISABLED')).toBe('停用');
    expect(isPagingOffsetOverLimit(52, 200)).toBe(true);
    expect(isPagingOffsetOverLimit(51, 200)).toBe(false);
    expect(DICT_PAGING_OFFSET_MESSAGE).toContain('分页偏移量超出上限');
    expect(DICT_ITEM_LOAD_FAILED_MESSAGE).toBe('字典项加载失败，已显示字典类型列表。');
  });

  it('删除类型禁用原因基于无筛选存在性状态与总数判定', () => {
    expect(buildDeleteTypeDisabledReason('loading', null)).toBe(DICT_DELETE_DISABLED_UNKNOWN);
    expect(buildDeleteTypeDisabledReason('error', null)).toBe(DICT_DELETE_DISABLED_UNKNOWN);
    expect(buildDeleteTypeDisabledReason('ready', 2)).toBe(DICT_DELETE_DISABLED_HAS_ITEMS);
    expect(buildDeleteTypeDisabledReason('ready', 0)).toBeNull();
  });

  it('映射 100005 场景一/二、幂等冲突、160001 至 160014 错误', () => {
    const withInput = mapDictWriteError(100005, { hasVersion: true, hasInput: true });
    const noInput = mapDictWriteError(100005, { hasVersion: true, hasInput: false });
    const createScene = mapDictWriteError(100005, { hasVersion: false });
    expect(withInput).toContain('请刷新数据后重试；你的输入已保留。');
    expect(noInput).toBe('数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。');
    expect(createScene).toBe('请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。');
    expect(mapDictWriteError(100006)).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(mapDictWriteError(160007)).toBe('存在字典项，不可删除。');
    expect(resolveDictFieldError(160001)).toMatchObject({
      field: 'dictCode',
      message: '字典类型编码已存在，请更换。',
    });
    expect(resolveDictFieldError(160002)).toMatchObject({
      field: 'dictCode',
      message: '字典类型编码不可修改。',
    });
    expect(resolveDictFieldError(160003)).toMatchObject({
      field: 'itemValue',
      message: '字典项值已存在，请更换。',
    });
    expect(resolveDictFieldError(160004)).toMatchObject({ field: 'itemValue', message: '请输入字典项值。' });
    expect(resolveDictFieldError(160005)).toMatchObject({ field: 'itemLabel', message: '请输入字典项标签。' });
    expect(resolveDictFieldError(160006)).toMatchObject({
      field: 'displayOrder',
      message: '显示顺序必须为正整数。',
    });
    expect(resolveDictFieldError(160008)).toMatchObject({
      field: 'enableStatus',
      message: '状态取值非法，请重新选择。',
    });
    expect(resolveDictFieldError(160014)).toMatchObject({
      field: 'dictName',
      message: '请输入字典类型名称。',
    });
  });

  it('校验字典类型表单并转换创建/编辑请求', () => {
    const invalid = validateDictTypeForm({
      dictCode: ' ',
      dictName: '',
      enableStatus: 'PAUSED' as never,
      remark: 'x'.repeat(501),
    }, 'create');
    expect(invalid.dictCode).toBe('请输入字典类型编码。');
    expect(invalid.dictName).toBe('请输入字典类型名称。');
    expect(invalid.enableStatus).toBe('状态取值非法，请重新选择。');
    expect(invalid.remark).toContain('500');

    const editInvalid = validateDictTypeForm({
      dictCode: '',
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      remark: '',
    }, 'edit');
    expect(editInvalid.dictCode).toBeUndefined();

    const createRequest = toCreateDictTypeRequest({
      dictCode: ' user_status ',
      dictName: ' 用户状态 ',
      enableStatus: 'ENABLED',
      remark: ' 备注 ',
    });
    expect(createRequest).toEqual({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      remark: '备注',
    });
    const updateRequest = toUpdateDictTypeRequest({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'DISABLED',
      remark: '',
    }, 3);
    expect(updateRequest).toEqual({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'DISABLED',
      remark: '',
      version: 3,
    });
  });

  it('校验字典项表单与筛选长度并转换请求', () => {
    const invalid = validateDictItemForm({
      itemValue: ' ',
      itemLabel: '',
      displayOrder: '0',
      enableStatus: 'ENABLED',
    });
    expect(invalid.itemValue).toBe('请输入字典项值。');
    expect(invalid.itemLabel).toBe('请输入字典项标签。');
    expect(invalid.displayOrder).toBe('显示顺序必须为正整数。');
    expect(validateDictItemForm({
      itemValue: 'x'.repeat(101),
      itemLabel: 'y'.repeat(129),
      displayOrder: '1.5',
      enableStatus: 'ENABLED',
    }).itemValue).toContain('100');
    expect(validateDictItemForm({
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: '1',
      enableStatus: 'ENABLED',
    })).toEqual({});
    expect(toCreateDictItemRequest({
      itemValue: ' 1 ',
      itemLabel: ' 启用 ',
      displayOrder: ' 2 ',
      enableStatus: 'ENABLED',
    })).toEqual({ itemValue: '1', itemLabel: '启用', displayOrder: 2, enableStatus: 'ENABLED' });
    expect(toUpdateDictItemRequest({
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: '2',
      enableStatus: 'DISABLED',
    }, 4)).toEqual({
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: 2,
      enableStatus: 'DISABLED',
      version: 4,
    });
    const filterErrors = validateItemFilterValues('x'.repeat(129), 'y'.repeat(101));
    expect(filterErrors.itemLabel).toContain('128');
    expect(filterErrors.itemValue).toContain('100');
    expect(validateItemFilterValues('启用', '1')).toEqual({});
  });
});
