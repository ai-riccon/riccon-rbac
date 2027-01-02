import { describe, expect, it } from 'vitest';

import {
  PARAM_READONLY_BANNER,
  PARAM_SORT_DESCRIPTION,
  enableStatusLabel,
  isPagingOffsetOverLimit,
  mapParamWriteError,
  resolveParamFieldError,
  toCreateParamRequest,
  toParamFormValues,
  toUpdateParamRequest,
  validateParamFilterValues,
  validateParamForm,
} from '@/views/config/param/configParamFormat';

describe('参数管理格式化与校验', () => {
  it('表单校验覆盖编码、名称、参数值必填、长度、状态与备注', () => {
    const errors = validateParamForm({
      paramCode: ' ',
      paramName: '',
      paramValue: '  ',
      remark: 'r'.repeat(501),
      enableStatus: 'PAUSED' as 'ENABLED',
    }, 'create');
    expect(errors).toEqual({
      paramCode: '请输入参数编码。',
      paramName: '请输入参数名称。',
      paramValue: '请输入参数值。',
      remark: '备注不能超过 500 个字符。',
      enableStatus: '状态取值非法，请重新选择。',
    });
    const tooLong = validateParamForm({
      paramCode: 'c'.repeat(101),
      paramName: 'n'.repeat(129),
      paramValue: 'v'.repeat(2001),
      remark: '',
      enableStatus: 'ENABLED',
    }, 'create');
    expect(tooLong.paramCode).toBe('参数编码不能超过 100 个字符。');
    expect(tooLong.paramName).toBe('参数名称不能超过 128 个字符。');
    expect(tooLong.paramValue).toBe('参数值不能超过 2000 个字符。');
    const editErrors = validateParamForm({
      paramCode: 'c'.repeat(101),
      paramName: '上传限制',
      paramValue: '10',
      remark: '',
      enableStatus: 'ENABLED',
    }, 'edit');
    expect(editErrors.paramCode).toBeUndefined();
  });

  it('筛选校验与偏移量上限', () => {
    expect(validateParamFilterValues('n'.repeat(129), 'c'.repeat(101))).toEqual({
      paramName: '参数名称筛选不能超过 128 个字符。',
      paramCode: '参数编码筛选不能超过 100 个字符。',
    });
    expect(isPagingOffsetOverLimit(52, 200)).toBe(true);
    expect(isPagingOffsetOverLimit(51, 200)).toBe(false);
  });

  it('错误映射覆盖 160008 至 160013、100005 场景区分与字段定位', () => {
    expect(resolveParamFieldError(160009)).toEqual({
      field: 'paramCode',
      message: '参数编码已存在，请更换。',
    });
    expect(resolveParamFieldError(160010)).toEqual({
      field: 'paramCode',
      message: '参数编码不可修改。',
    });
    expect(resolveParamFieldError(160011)).toEqual({
      field: 'paramName',
      message: '请输入参数名称。',
    });
    expect(resolveParamFieldError(160012)).toEqual({
      field: 'paramValue',
      message: '请输入参数值。',
    });
    expect(resolveParamFieldError(160008)).toEqual({
      field: 'enableStatus',
      message: '状态取值非法，请重新选择。',
    });
    expect(mapParamWriteError(160013)).toBe('参数已停用，不返回参数值。');
    expect(mapParamWriteError(100005, { hasVersion: true, hasInput: true }))
      .toBe('数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。');
    expect(mapParamWriteError(100005, { hasVersion: true, hasInput: false }))
      .toBe('数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。');
    expect(mapParamWriteError(100005, { hasVersion: false, hasInput: true }))
      .toBe('请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。');
    expect(mapParamWriteError(100006)).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(mapParamWriteError(-1)).toBe('网络异常，未能完成请求。请检查网络后重试。');
  });

  it('请求转换与表单回填保持契约字段', () => {
    const values = {
      paramCode: ' sys.upload.limit ',
      paramName: ' 上传限制 ',
      paramValue: '10',
      remark: ' 备注 ',
      enableStatus: 'ENABLED' as const,
    };
    expect(toCreateParamRequest(values)).toEqual({
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
      enableStatus: 'ENABLED',
      remark: '备注',
    });
    expect(toUpdateParamRequest(values, 3)).toEqual({
      paramName: '上传限制',
      paramValue: '10',
      remark: '备注',
      version: 3,
    });
    expect(toParamFormValues({
      paramId: '12',
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
      enableStatus: 'DISABLED',
      remark: '备注',
      version: 3,
    })).toEqual({
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
      remark: '备注',
      enableStatus: 'DISABLED',
    });
    expect(toParamFormValues(null)).toEqual({
      paramCode: '',
      paramName: '',
      paramValue: '',
      remark: '',
      enableStatus: 'ENABLED',
    });
  });

  it('常量文案与枚举标签符合 P10 契约', () => {
    expect(PARAM_SORT_DESCRIPTION).toBe('排序：创建时间降序');
    expect(PARAM_READONLY_BANNER).toBe('只读模式：仅可查看参数列表。');
    expect(enableStatusLabel('ENABLED')).toBe('启用');
    expect(enableStatusLabel('DISABLED')).toBe('停用');
  });
});
