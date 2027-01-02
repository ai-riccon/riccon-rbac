import type {
  CreateDictItemRequest,
  CreateDictTypeRequest,
  DictEnableStatus,
  DictTypeItem,
  UpdateDictItemRequest,
  UpdateDictTypeRequest,
} from '@/api/config-dict';

export type DictFormMode = 'create' | 'edit';

export interface DictTypeFormValues {
  dictCode: string;
  dictName: string;
  enableStatus: DictEnableStatus;
  remark: string;
}

export interface DictItemFormValues {
  itemValue: string;
  itemLabel: string;
  displayOrder: string;
  enableStatus: DictEnableStatus;
}

export type DictTypeField = 'dictCode' | 'dictName' | 'enableStatus' | 'remark';
export type DictItemField = 'itemValue' | 'itemLabel' | 'displayOrder' | 'enableStatus';
export type DictFieldName = DictTypeField | DictItemField;

export type DictFormErrors = Partial<Record<DictFieldName, string>>;

export interface DictFieldErrorInfo {
  field?: DictFieldName;
  message: string;
}

export interface DictWriteErrorOptions {
  hasVersion?: boolean;
  hasInput?: boolean;
}

export type DictExistenceStatus = 'idle' | 'loading' | 'ready' | 'error';

export const DICT_TYPE_SORT_DESCRIPTION = '排序：创建时间降序';
export const DICT_ITEM_SORT_DESCRIPTION = '排序：显示顺序升序';
export const DICT_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少字典管理查询权限（sys:dict:list）。';
export const DICT_TYPE_LOAD_FAILED_MESSAGE = '字典类型加载失败。请检查网络后重试。';
export const DICT_ITEM_LOAD_FAILED_MESSAGE = '字典项加载失败，已显示字典类型列表。';
export const DICT_REPLAY_MESSAGE = '该请求已处理（重放响应），未重复执行操作。';
export const DICT_READONLY_BANNER = '只读模式：仅可查看字典类型与字典项。';
export const DICT_NO_SELECTION_MESSAGE = '请从左侧选择字典类型，查看并维护字典项。';
export const DICT_DELETE_DISABLED_HAS_ITEMS = '存在字典项，不可删除';
export const DICT_DELETE_DISABLED_UNKNOWN = '正在确认字典项或字典项数量加载失败，请重试后再试';
export const DICT_PAGING_OFFSET_MESSAGE = '分页偏移量超出上限，请缩小筛选范围或减少每页条数。';
export const DICT_ITEM_RETRY_LABEL = '重试加载字典项';

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const MAX_TYPE_CODE_LENGTH = 64;
const MAX_TYPE_NAME_LENGTH = 128;
const MAX_REMARK_LENGTH = 500;
const MAX_ITEM_VALUE_LENGTH = 100;
const MAX_ITEM_LABEL_LENGTH = 128;
const MAX_PAGE_OFFSET = 10000;
const POSITIVE_INTEGER_PATTERN = /^[1-9][0-9]*$/;

export function enableStatusLabel(status: DictEnableStatus): string {
  return status === 'ENABLED' ? '启用' : '停用';
}

export function mapDictTypeLoadError(errorCode: number | null): string {
  if (errorCode === 100003) {
    return DICT_FORBIDDEN_MESSAGE;
  }
  return DICT_TYPE_LOAD_FAILED_MESSAGE;
}

export function mapDictWriteError(errorCode: number | null, options: DictWriteErrorOptions = {}): string {
  switch (errorCode) {
    case 100001:
      return '请求参数不合法，请检查输入后重试。';
    case 100002:
      return '登录状态已失效，请重新登录。';
    case 100003:
      return '无权限执行该操作。';
    case 100004:
      return '目标资源不存在或已被删除，请刷新列表后重试。';
    case 100005:
      if (options.hasVersion) {
        if (options.hasInput === false) {
          return '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。';
        }
        return '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。';
      }
      return '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。';
    case 100006:
      return '请求参数与上次提交不一致，请关闭后重新操作。';
    case 100007:
      return '系统繁忙，请稍后重试。';
    case 100500:
      return '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
    case -1:
      return NETWORK_ERROR_MESSAGE;
    case 160007:
      return '存在字典项，不可删除。';
    case 160008:
      return '状态取值非法，请重新选择。';
    case 110006:
      return '密码已过期，请先修改密码。';
    case 110007:
      return '须先修改密码后再继续操作。';
    default:
      return '操作失败，请稍后重试。';
  }
}

export function resolveDictFieldError(errorCode: number | null): DictFieldErrorInfo {
  switch (errorCode) {
    case 160001:
      return { field: 'dictCode', message: '字典类型编码已存在，请更换。' };
    case 160002:
      return { field: 'dictCode', message: '字典类型编码不可修改。' };
    case 160003:
      return { field: 'itemValue', message: '字典项值已存在，请更换。' };
    case 160004:
      return { field: 'itemValue', message: '请输入字典项值。' };
    case 160005:
      return { field: 'itemLabel', message: '请输入字典项标签。' };
    case 160006:
      return { field: 'displayOrder', message: '显示顺序必须为正整数。' };
    case 160008:
      return { field: 'enableStatus', message: '状态取值非法，请重新选择。' };
    case 160014:
      return { field: 'dictName', message: '请输入字典类型名称。' };
    default:
      return { message: mapDictWriteError(errorCode) };
  }
}

export function validateDictTypeForm(
  values: DictTypeFormValues,
  mode: DictFormMode,
): DictFormErrors {
  const errors: DictFormErrors = {};
  if (mode === 'create') {
    const dictCode = values.dictCode.trim();
    if (!dictCode) {
      errors.dictCode = '请输入字典类型编码。';
    } else if (dictCode.length > MAX_TYPE_CODE_LENGTH) {
      errors.dictCode = '字典类型编码不能超过 64 个字符。';
    }
  }
  const dictName = values.dictName.trim();
  if (!dictName) {
    errors.dictName = '请输入字典类型名称。';
  } else if (dictName.length > MAX_TYPE_NAME_LENGTH) {
    errors.dictName = '字典类型名称不能超过 128 个字符。';
  }
  if (values.enableStatus !== 'ENABLED' && values.enableStatus !== 'DISABLED') {
    errors.enableStatus = '状态取值非法，请重新选择。';
  }
  if (values.remark.length > MAX_REMARK_LENGTH) {
    errors.remark = '备注不能超过 500 个字符。';
  }
  return errors;
}

export function validateDictItemForm(values: DictItemFormValues): DictFormErrors {
  const errors: DictFormErrors = {};
  const itemValue = values.itemValue.trim();
  if (!itemValue) {
    errors.itemValue = '请输入字典项值。';
  } else if (itemValue.length > MAX_ITEM_VALUE_LENGTH) {
    errors.itemValue = '字典项值不能超过 100 个字符。';
  }
  const itemLabel = values.itemLabel.trim();
  if (!itemLabel) {
    errors.itemLabel = '请输入字典项标签。';
  } else if (itemLabel.length > MAX_ITEM_LABEL_LENGTH) {
    errors.itemLabel = '字典项标签不能超过 128 个字符。';
  }
  if (!POSITIVE_INTEGER_PATTERN.test(values.displayOrder.trim())) {
    errors.displayOrder = '显示顺序必须为正整数。';
  }
  if (values.enableStatus !== 'ENABLED' && values.enableStatus !== 'DISABLED') {
    errors.enableStatus = '状态取值非法，请重新选择。';
  }
  return errors;
}

export function validateItemFilterValues(itemLabel: string, itemValue: string): {
  itemLabel?: string;
  itemValue?: string;
} {
  const errors: { itemLabel?: string; itemValue?: string } = {};
  if (itemLabel.length > MAX_ITEM_LABEL_LENGTH) {
    errors.itemLabel = '标签筛选不能超过 128 个字符。';
  }
  if (itemValue.length > MAX_ITEM_VALUE_LENGTH) {
    errors.itemValue = '值筛选不能超过 100 个字符。';
  }
  return errors;
}

export function toCreateDictTypeRequest(values: DictTypeFormValues): CreateDictTypeRequest {
  return {
    dictCode: values.dictCode.trim(),
    dictName: values.dictName.trim(),
    enableStatus: values.enableStatus,
    remark: values.remark.trim(),
  };
}

export function toUpdateDictTypeRequest(
  values: DictTypeFormValues,
  version: number,
): UpdateDictTypeRequest {
  return {
    dictCode: values.dictCode.trim(),
    dictName: values.dictName.trim(),
    enableStatus: values.enableStatus,
    remark: values.remark.trim(),
    version,
  };
}

export function toCreateDictItemRequest(values: DictItemFormValues): CreateDictItemRequest {
  return {
    itemValue: values.itemValue.trim(),
    itemLabel: values.itemLabel.trim(),
    displayOrder: Number(values.displayOrder.trim()),
    enableStatus: values.enableStatus,
  };
}

export function toUpdateDictItemRequest(
  values: DictItemFormValues,
  version: number,
): UpdateDictItemRequest {
  return { ...toCreateDictItemRequest(values), enableStatus: values.enableStatus, version };
}

export function isPagingOffsetOverLimit(pageNum: number, pageSize: number): boolean {
  return (pageNum - 1) * pageSize > MAX_PAGE_OFFSET;
}

export function buildDeleteTypeDisabledReason(
  status: DictExistenceStatus,
  total: number | null,
): string | null {
  if (status === 'ready' && total !== null) {
    return total > 0 ? DICT_DELETE_DISABLED_HAS_ITEMS : null;
  }
  return DICT_DELETE_DISABLED_UNKNOWN;
}

export function toTypeFormValues(type: DictTypeItem | null): DictTypeFormValues {
  return {
    dictCode: type?.dictCode ?? '',
    dictName: type?.dictName ?? '',
    enableStatus: type?.enableStatus ?? 'ENABLED',
    remark: type?.remark ?? '',
  };
}
