import type {
  CreateParamRequest,
  ParamEnableStatus,
  ParamItem,
  UpdateParamRequest,
} from '@/api/config-param';

export type ParamFormMode = 'create' | 'edit';

export interface ParamFormValues {
  paramCode: string;
  paramName: string;
  paramValue: string;
  remark: string;
  enableStatus: ParamEnableStatus;
}

export type ParamFormField = 'paramCode' | 'paramName' | 'paramValue' | 'remark' | 'enableStatus';

export type ParamFormErrors = Partial<Record<ParamFormField, string>>;

export interface ParamFieldErrorInfo {
  field?: ParamFormField;
  message: string;
}

export interface ParamWriteErrorOptions {
  hasVersion?: boolean;
  hasInput?: boolean;
}

export const PARAM_SORT_DESCRIPTION = '排序：创建时间降序';
export const PARAM_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少参数管理查询权限（sys:param:list）。';
export const PARAM_LOAD_FAILED_MESSAGE = '参数列表加载失败。请稍后重试，或检查网络连接。';
export const PARAM_READONLY_BANNER = '只读模式：仅可查看参数列表。';
export const PARAM_REPLAY_MESSAGE = '该请求已处理（重放响应），未重复执行操作。';
export const PARAM_PAGING_OFFSET_MESSAGE = '分页偏移量超出上限，请缩小筛选范围或减少每页条数。';
export const PARAM_EMPTY_DESCRIPTION = '创建参数后可供业务按编码读取。';
export const PARAM_FILTER_EMPTY_TITLE = '没有符合筛选条件的参数';

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const MAX_PARAM_CODE_LENGTH = 100;
const MAX_PARAM_NAME_LENGTH = 128;
const MAX_PARAM_VALUE_LENGTH = 2000;
const MAX_REMARK_LENGTH = 500;
const MAX_PAGE_OFFSET = 10000;

export function enableStatusLabel(status: ParamEnableStatus): string {
  return status === 'ENABLED' ? '启用' : '停用';
}

export function mapParamLoadError(errorCode: number | null): string {
  if (errorCode === 100003) {
    return PARAM_FORBIDDEN_MESSAGE;
  }
  return PARAM_LOAD_FAILED_MESSAGE;
}

export function mapParamWriteError(errorCode: number | null, options: ParamWriteErrorOptions = {}): string {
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
    case 160008:
      return '状态取值非法，请重新选择。';
    case 160009:
      return '参数编码已存在，请更换。';
    case 160010:
      return '参数编码不可修改。';
    case 160011:
      return '请输入参数名称。';
    case 160012:
      return '请输入参数值。';
    case 160013:
      return '参数已停用，不返回参数值。';
    case 110006:
      return '密码已过期，请先修改密码。';
    case 110007:
      return '须先修改密码后再继续操作。';
    default:
      return '操作失败，请稍后重试。';
  }
}

export function resolveParamFieldError(errorCode: number | null): ParamFieldErrorInfo {
  switch (errorCode) {
    case 160008:
      return { field: 'enableStatus', message: '状态取值非法，请重新选择。' };
    case 160009:
      return { field: 'paramCode', message: '参数编码已存在，请更换。' };
    case 160010:
      return { field: 'paramCode', message: '参数编码不可修改。' };
    case 160011:
      return { field: 'paramName', message: '请输入参数名称。' };
    case 160012:
      return { field: 'paramValue', message: '请输入参数值。' };
    default:
      return { message: mapParamWriteError(errorCode) };
  }
}

export function validateParamForm(values: ParamFormValues, mode: ParamFormMode): ParamFormErrors {
  const errors: ParamFormErrors = {};
  if (mode === 'create') {
    const paramCode = values.paramCode.trim();
    if (!paramCode) {
      errors.paramCode = '请输入参数编码。';
    } else if (paramCode.length > MAX_PARAM_CODE_LENGTH) {
      errors.paramCode = '参数编码不能超过 100 个字符。';
    }
  }
  const paramName = values.paramName.trim();
  if (!paramName) {
    errors.paramName = '请输入参数名称。';
  } else if (paramName.length > MAX_PARAM_NAME_LENGTH) {
    errors.paramName = '参数名称不能超过 128 个字符。';
  }
  if (!values.paramValue.trim()) {
    errors.paramValue = '请输入参数值。';
  } else if (values.paramValue.length > MAX_PARAM_VALUE_LENGTH) {
    errors.paramValue = '参数值不能超过 2000 个字符。';
  }
  if (values.remark.length > MAX_REMARK_LENGTH) {
    errors.remark = '备注不能超过 500 个字符。';
  }
  if (values.enableStatus !== 'ENABLED' && values.enableStatus !== 'DISABLED') {
    errors.enableStatus = '状态取值非法，请重新选择。';
  }
  return errors;
}

export function validateParamFilterValues(paramName: string, paramCode: string): {
  paramName?: string;
  paramCode?: string;
} {
  const errors: { paramName?: string; paramCode?: string } = {};
  if (paramName.length > MAX_PARAM_NAME_LENGTH) {
    errors.paramName = '参数名称筛选不能超过 128 个字符。';
  }
  if (paramCode.length > MAX_PARAM_CODE_LENGTH) {
    errors.paramCode = '参数编码筛选不能超过 100 个字符。';
  }
  return errors;
}

export function toCreateParamRequest(values: ParamFormValues): CreateParamRequest {
  return {
    paramCode: values.paramCode.trim(),
    paramName: values.paramName.trim(),
    paramValue: values.paramValue,
    enableStatus: values.enableStatus,
    remark: values.remark.trim(),
  };
}

export function toUpdateParamRequest(values: ParamFormValues, version: number): UpdateParamRequest {
  return {
    paramName: values.paramName.trim(),
    paramValue: values.paramValue,
    remark: values.remark.trim(),
    version,
  };
}

export function toParamFormValues(param: ParamItem | null): ParamFormValues {
  return {
    paramCode: param?.paramCode ?? '',
    paramName: param?.paramName ?? '',
    paramValue: param?.paramValue ?? '',
    remark: param?.remark ?? '',
    enableStatus: param?.enableStatus ?? 'ENABLED',
  };
}

export function isPagingOffsetOverLimit(pageNum: number, pageSize: number): boolean {
  return (pageNum - 1) * pageSize > MAX_PAGE_OFFSET;
}
