import type {
  SecurityPolicy,
  UpdateSecurityPolicyRequest,
} from '@/api/security-policy';

export type SecurityPolicyField =
  | 'passwordMinLength'
  | 'passwordMaxLength'
  | 'passwordRequiredCategories'
  | 'passwordExpireDays'
  | 'sessionIdleMinutes'
  | 'sessionAbsoluteHours'
  | 'captchaExpireMinutes'
  | 'loginFailThreshold'
  | 'loginLockMinutes';

export type SecurityPolicyValues = Record<SecurityPolicyField, string>;

export type SecurityPolicyFormErrors = Partial<Record<SecurityPolicyField, string>>;

export type SecurityPolicyGroupKey = 'password' | 'session' | 'login';

export interface SecurityPolicyFieldDefinition {
  field: SecurityPolicyField;
  label: string;
  unit: string;
  min: number;
  max: number;
  defaultValue: number;
  hint: string;
}

export interface SecurityPolicyFieldGroup {
  key: SecurityPolicyGroupKey;
  title: string;
  fields: SecurityPolicyFieldDefinition[];
}

export interface SecurityPolicyWriteErrorInfo {
  message: string;
  showRefresh: boolean;
  fieldErrors: SecurityPolicyFormErrors;
}

export const SECURITY_POLICY_FIELDS: SecurityPolicyField[] = [
  'passwordMinLength',
  'passwordMaxLength',
  'passwordRequiredCategories',
  'passwordExpireDays',
  'sessionIdleMinutes',
  'sessionAbsoluteHours',
  'captchaExpireMinutes',
  'loginFailThreshold',
  'loginLockMinutes',
];

export const SECURITY_POLICY_FIELD_DEFINITIONS: SecurityPolicyFieldDefinition[] = [
  {
    field: 'passwordMinLength',
    label: '密码最小长度',
    unit: '个字符',
    min: 6,
    max: 20,
    defaultValue: 8,
    hint: '个字符，范围 6 至 20，默认 8',
  },
  {
    field: 'passwordMaxLength',
    label: '密码最大长度',
    unit: '个字符',
    min: 8,
    max: 32,
    defaultValue: 20,
    hint: '个字符，范围 8 至 32，默认 20',
  },
  {
    field: 'passwordRequiredCategories',
    label: '必需字符类别数',
    unit: '类',
    min: 2,
    max: 4,
    defaultValue: 3,
    hint: '类，范围 2 至 4，默认 3',
  },
  {
    field: 'passwordExpireDays',
    label: '密码有效期',
    unit: '天',
    min: 1,
    max: 365,
    defaultValue: 90,
    hint: '天，范围 1 至 365，默认 90',
  },
  {
    field: 'sessionIdleMinutes',
    label: '会话空闲有效期',
    unit: '分钟',
    min: 5,
    max: 120,
    defaultValue: 30,
    hint: '分钟，范围 5 至 120，默认 30',
  },
  {
    field: 'sessionAbsoluteHours',
    label: '会话绝对有效期',
    unit: '小时',
    min: 1,
    max: 24,
    defaultValue: 8,
    hint: '小时，范围 1 至 24，默认 8',
  },
  {
    field: 'captchaExpireMinutes',
    label: '图形验证码有效期',
    unit: '分钟',
    min: 1,
    max: 10,
    defaultValue: 5,
    hint: '分钟，范围 1 至 10，默认 5',
  },
  {
    field: 'loginFailThreshold',
    label: '连续登录失败阈值',
    unit: '次',
    min: 3,
    max: 10,
    defaultValue: 5,
    hint: '次，范围 3 至 10，默认 5',
  },
  {
    field: 'loginLockMinutes',
    label: '登录锁定时长',
    unit: '分钟',
    min: 1,
    max: 60,
    defaultValue: 15,
    hint: '分钟，范围 1 至 60，默认 15',
  },
];

export const SECURITY_POLICY_GROUPS: SecurityPolicyFieldGroup[] = [
  {
    key: 'password',
    title: '密码策略',
    fields: SECURITY_POLICY_FIELD_DEFINITIONS.slice(0, 4),
  },
  {
    key: 'session',
    title: '会话与验证码',
    fields: SECURITY_POLICY_FIELD_DEFINITIONS.slice(4, 7),
  },
  {
    key: 'login',
    title: '登录保护',
    fields: SECURITY_POLICY_FIELD_DEFINITIONS.slice(7, 9),
  },
];

export const SECURITY_POLICY_DEFAULTS: SecurityPolicy = {
  passwordMinLength: 8,
  passwordMaxLength: 20,
  passwordRequiredCategories: 3,
  passwordExpireDays: 90,
  sessionIdleMinutes: 30,
  sessionAbsoluteHours: 8,
  captchaExpireMinutes: 5,
  loginFailThreshold: 5,
  loginLockMinutes: 15,
  version: 0,
};

export const SECURITY_POLICY_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少安全策略查看权限（sys:security-policy:view）。';
export const SECURITY_POLICY_LOAD_FAILED_MESSAGE =
  '安全策略加载失败。请稍后重试，或联系管理员检查服务状态。';
export const SECURITY_POLICY_READONLY_MESSAGE =
  '只读模式：当前账号仅有查看权限（sys:security-policy:view），修改入口已隐藏，表单字段为只读。';
export const SECURITY_POLICY_SUCCESS_MESSAGE =
  '安全策略已保存，新策略已立即生效，变更已记录审计。';
export const SECURITY_POLICY_SAVE_FAILED_MESSAGE =
  '保存失败；你的输入已保留，请按提示修正后重试。';
export const SECURITY_POLICY_CONFLICT_MESSAGE =
  '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。';
export const SECURITY_POLICY_REPLAY_MESSAGE = '该请求已处理（重放响应），未重复执行操作。';
export const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

const CROSS_LENGTH_ERROR = '密码最小长度不能大于密码最大长度，请调整后重试。';
const INTEGER_PATTERN = /^-?\d+$/;

const FIELD_DEFINITION_BY_FIELD = new Map<SecurityPolicyField, SecurityPolicyFieldDefinition>(
  SECURITY_POLICY_FIELD_DEFINITIONS.map((definition) => [definition.field, definition]),
);

export function createFormValues(policy: SecurityPolicy): SecurityPolicyValues {
  return {
    passwordMinLength: String(policy.passwordMinLength),
    passwordMaxLength: String(policy.passwordMaxLength),
    passwordRequiredCategories: String(policy.passwordRequiredCategories),
    passwordExpireDays: String(policy.passwordExpireDays),
    sessionIdleMinutes: String(policy.sessionIdleMinutes),
    sessionAbsoluteHours: String(policy.sessionAbsoluteHours),
    captchaExpireMinutes: String(policy.captchaExpireMinutes),
    loginFailThreshold: String(policy.loginFailThreshold),
    loginLockMinutes: String(policy.loginLockMinutes),
  };
}

/**
 * 校验安全策略表单（可脱离组件运行）：整数格式、9 项范围与最小长度不大于最大长度联动。
 */
export function validateSecurityPolicyForm(values: SecurityPolicyValues): SecurityPolicyFormErrors {
  const errors: SecurityPolicyFormErrors = {};
  for (const definition of SECURITY_POLICY_FIELD_DEFINITIONS) {
    const error = validateField(definition, values[definition.field]);
    if (error) {
      errors[definition.field] = error;
    }
  }
  const minLengthError = errors.passwordMinLength;
  const maxLengthError = errors.passwordMaxLength;
  if (!minLengthError && !maxLengthError) {
    const minLength = Number(values.passwordMinLength.trim());
    const maxLength = Number(values.passwordMaxLength.trim());
    if (minLength > maxLength) {
      errors.passwordMaxLength = CROSS_LENGTH_ERROR;
    }
  }
  return errors;
}

export function validateSecurityPolicyField(
  values: SecurityPolicyValues,
  field: SecurityPolicyField,
): string | undefined {
  return validateSecurityPolicyForm(values)[field];
}

function validateField(definition: SecurityPolicyFieldDefinition, rawValue: string): string | undefined {
  const text = rawValue.trim();
  if (!INTEGER_PATTERN.test(text)) {
    return `${definition.label}必须为整数，请输入范围内的整数。`;
  }
  const value = Number(text);
  if (!Number.isSafeInteger(value) || value < definition.min || value > definition.max) {
    return `${definition.label}须在 ${definition.min} 至 ${definition.max} 范围内，请调整后重试。`;
  }
  return undefined;
}

export function toUpdateRequest(
  values: SecurityPolicyValues,
  version: number,
): UpdateSecurityPolicyRequest {
  return {
    passwordMinLength: Number(values.passwordMinLength.trim()),
    passwordMaxLength: Number(values.passwordMaxLength.trim()),
    passwordRequiredCategories: Number(values.passwordRequiredCategories.trim()),
    passwordExpireDays: Number(values.passwordExpireDays.trim()),
    sessionIdleMinutes: Number(values.sessionIdleMinutes.trim()),
    sessionAbsoluteHours: Number(values.sessionAbsoluteHours.trim()),
    captchaExpireMinutes: Number(values.captchaExpireMinutes.trim()),
    loginFailThreshold: Number(values.loginFailThreshold.trim()),
    loginLockMinutes: Number(values.loginLockMinutes.trim()),
    version,
  };
}

/**
 * 从 110013 服务端消息中识别具体非法参数字段名，将服务端说明落到对应字段。
 */
export function parseServerFieldErrors(message: string | undefined): SecurityPolicyFormErrors {
  if (!message) {
    return {};
  }
  const errors: SecurityPolicyFormErrors = {};
  for (const field of SECURITY_POLICY_FIELDS) {
    if (message.includes(field) && FIELD_DEFINITION_BY_FIELD.has(field)) {
      errors[field] = message;
    }
  }
  return errors;
}

/**
 * 将保存错误码映射为页内提示、字段级错误与「刷新数据/重试」操作。
 */
export function resolveSecurityPolicyWriteError(
  errorCode: number | null | undefined,
  serverMessage?: string,
): SecurityPolicyWriteErrorInfo {
  switch (errorCode) {
    case 110013: {
      const message = serverMessage?.trim() || '安全策略参数不合法';
      return { message, showRefresh: false, fieldErrors: parseServerFieldErrors(message) };
    }
    case 100001:
      return { message: '请求参数不合法，请检查输入后重试。', showRefresh: false, fieldErrors: {} };
    case 100002:
      return { message: '登录状态已失效，请重新登录。', showRefresh: false, fieldErrors: {} };
    case 100003:
      return { message: '无权限执行该操作。', showRefresh: false, fieldErrors: {} };
    case 100005:
      return { message: SECURITY_POLICY_CONFLICT_MESSAGE, showRefresh: true, fieldErrors: {} };
    case 100006:
      return {
        message: '请求参数与上次提交不一致，请关闭后重新操作。',
        showRefresh: false,
        fieldErrors: {},
      };
    case 100007:
      return { message: '系统繁忙，请稍后重试。', showRefresh: false, fieldErrors: {} };
    case 100500:
      return {
        message: '服务暂时不可用，请稍后重试；若持续出现请联系管理员。',
        showRefresh: false,
        fieldErrors: {},
      };
    case 110006:
      return { message: '密码已过期，请先修改密码。', showRefresh: false, fieldErrors: {} };
    case 110007:
      return { message: '须先修改密码后再继续操作。', showRefresh: false, fieldErrors: {} };
    case -1:
      return { message: NETWORK_ERROR_MESSAGE, showRefresh: false, fieldErrors: {} };
    default:
      return { message: SECURITY_POLICY_SAVE_FAILED_MESSAGE, showRefresh: false, fieldErrors: {} };
  }
}

export function fieldLabel(field: SecurityPolicyField): string {
  return FIELD_DEFINITION_BY_FIELD.get(field)?.label ?? field;
}
