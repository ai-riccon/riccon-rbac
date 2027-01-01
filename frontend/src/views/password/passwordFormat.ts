import type { PasswordField, PasswordFormErrors, PasswordFormValues } from '@/stores/password';

export const PASSWORD_CHANGE_DEFAULT_DESCRIPTION =
  '修改本人密码；修改成功后当前会话保持有效，你的其他在线会话将立即失效。';
export const PASSWORD_CHANGE_REQUIRED_WARNING =
  '首次登录或密码已被重置，请先修改密码。完成前仅可修改密码与退出登录。';
export const PASSWORD_CHANGE_EXPIRED_WARNING =
  '密码已过期，请先修改密码。完成前仅可修改密码与退出登录。';
export const PASSWORD_CHANGE_SUCCESS_MESSAGE = '密码修改成功。当前会话保持有效，其他在线会话已失效。';
export const PASSWORD_CHANGE_RESTORED_MESSAGE = '已恢复已授权功能，正在进入管理端…';
export const PASSWORD_CHANGE_REPLAY_MESSAGE =
  '本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。';
export const PASSWORD_CHANGE_FAILED_MESSAGE = '修改密码失败，请稍后重试；你的输入已保留。';
export const PASSWORD_CHANGE_CONFLICT_MESSAGE =
  '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。';
export const PASSWORD_CHANGE_IDEMPOTENCY_MISMATCH_MESSAGE = '请求参数与上次提交不一致，请关闭后重新操作。';
export const PASSWORD_CHANGE_SERVICE_BUSY_MESSAGE = '系统繁忙，请稍后重试。';
export const PASSWORD_CHANGE_INTERNAL_ERROR_MESSAGE =
  '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
export const PASSWORD_CHANGE_NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export type PasswordForcedReason = 'change-required' | 'expired';

export interface PasswordErrorPresentation {
  message: string;
  fieldErrors: PasswordFormErrors;
  retryable: boolean;
}

export function validatePasswordForm(values: PasswordFormValues): PasswordFormErrors {
  const errors: PasswordFormErrors = {};
  if (values.oldPassword.length === 0) {
    errors.oldPassword = '请输入原密码。';
  }
  if (values.newPassword.length === 0) {
    errors.newPassword = '请输入新密码。';
  }
  if (values.confirmPassword.length === 0) {
    errors.confirmPassword = '请输入确认新密码。';
  } else if (values.newPassword.length > 0 && values.newPassword !== values.confirmPassword) {
    errors.confirmPassword = '两次输入的新密码不一致，请重新确认。';
  }
  return errors;
}

export function validateSinglePasswordField(
  values: PasswordFormValues,
  field: PasswordField,
): string | undefined {
  return validatePasswordForm(values)[field];
}

function policyFieldMessage(serverMessage: string, fallback: string, fix: string): string {
  const base = serverMessage.trim() || fallback;
  return `${base}，${fix}`;
}

/**
 * 将修改本人密码接口错误码映射为页内错误或字段错误，密码值不进入提示文本。
 */
export function resolvePasswordChangeError(
  code: number | null | undefined,
  serverMessage: string,
): PasswordErrorPresentation {
  switch (code) {
    case 110011:
      return {
        message: '',
        fieldErrors: { oldPassword: '原密码不正确，请重新输入。' },
        retryable: false,
      };
    case 110012:
      return {
        message: '',
        fieldErrors: { confirmPassword: '两次输入的新密码不一致，请重新确认。' },
        retryable: false,
      };
    case 110008:
      return {
        message: '',
        fieldErrors: {
          newPassword: policyFieldMessage(serverMessage, '密码长度不满足要求', '请增加密码长度后重试。'),
        },
        retryable: false,
      };
    case 110009:
      return {
        message: '',
        fieldErrors: {
          newPassword: policyFieldMessage(serverMessage, '密码长度超出上限', '请缩短密码后重试。'),
        },
        retryable: false,
      };
    case 110010:
      return {
        message: '',
        fieldErrors: {
          newPassword: policyFieldMessage(
            serverMessage,
            '密码字符类别数量不足',
            '请补充大写字母、小写字母、数字或特殊字符后重试。',
          ),
        },
        retryable: false,
      };
    case 100005:
      return { message: PASSWORD_CHANGE_CONFLICT_MESSAGE, fieldErrors: {}, retryable: false };
    case 100006:
      return {
        message: PASSWORD_CHANGE_IDEMPOTENCY_MISMATCH_MESSAGE,
        fieldErrors: {},
        retryable: false,
      };
    case 100007:
      return { message: PASSWORD_CHANGE_SERVICE_BUSY_MESSAGE, fieldErrors: {}, retryable: false };
    case 100500:
      return { message: PASSWORD_CHANGE_INTERNAL_ERROR_MESSAGE, fieldErrors: {}, retryable: false };
    case -1:
      return { message: PASSWORD_CHANGE_NETWORK_ERROR_MESSAGE, fieldErrors: {}, retryable: true };
    default:
      return {
        message: serverMessage.trim() || PASSWORD_CHANGE_FAILED_MESSAGE,
        fieldErrors: {},
        retryable: false,
      };
  }
}

export function resolveForcedReason(input: {
  passwordChangeRequired?: boolean;
  passwordExpired?: boolean;
  queryReason?: unknown;
}): PasswordForcedReason | null {
  if (input.passwordExpired === true || input.queryReason === 'expired') {
    return 'expired';
  }
  if (input.passwordChangeRequired === true || input.queryReason === 'change-required') {
    return 'change-required';
  }
  return null;
}

export function forcedWarningMessage(reason: PasswordForcedReason): string {
  return reason === 'expired' ? PASSWORD_CHANGE_EXPIRED_WARNING : PASSWORD_CHANGE_REQUIRED_WARNING;
}

export function buildSuccessMessage(forced: boolean, replay: boolean): string {
  if (replay) {
    return PASSWORD_CHANGE_REPLAY_MESSAGE;
  }
  return forced
    ? `${PASSWORD_CHANGE_SUCCESS_MESSAGE}${PASSWORD_CHANGE_RESTORED_MESSAGE}`
    : PASSWORD_CHANGE_SUCCESS_MESSAGE;
}

/**
 * 强制模式改密成功后仅允许跳回站内原目标路径（排除 //、/login 与 P02 自身），否则进入首页。
 */
export function resolvePostChangePath(redirect: unknown, forced: boolean): string | null {
  if (!forced) {
    return null;
  }
  if (
    typeof redirect === 'string' &&
    redirect.startsWith('/') &&
    !redirect.startsWith('//') &&
    redirect !== '/login' &&
    redirect !== '/password'
  ) {
    return redirect;
  }
  return '/';
}
