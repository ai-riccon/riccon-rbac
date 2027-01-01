import { isBusinessError } from '@/api/http';

export type LoginErrorAction =
  | 'clearCaptchaAndRefresh'
  | 'clearPasswordCaptchaAndRefresh'
  | 'preserveAll';

export interface LoginErrorPresentation {
  message: string;
  action: LoginErrorAction;
}

const CAPTCHA_INVALID_MESSAGE = '验证码无效或已过期，请重新输入并刷新验证码。';
const BAD_CREDENTIALS_MESSAGE = '账号或密码错误，请重新输入。';
const ACCOUNT_DISABLED_MESSAGE = '账号已停用，请联系管理员。';
const RATE_LIMITED_MESSAGE = '请求过于频繁，请稍后重试。';
const SERVICE_BUSY_MESSAGE = '系统繁忙，请稍后重试。';
const INTERNAL_ERROR_MESSAGE = '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export function mapLoginError(error: unknown): LoginErrorPresentation {
  if (!isBusinessError(error)) {
    return { message: NETWORK_ERROR_MESSAGE, action: 'preserveAll' };
  }
  switch (error.code) {
    case 110001:
      return { message: CAPTCHA_INVALID_MESSAGE, action: 'clearCaptchaAndRefresh' };
    case 110002:
      return { message: BAD_CREDENTIALS_MESSAGE, action: 'clearPasswordCaptchaAndRefresh' };
    case 110003:
      return { message: ACCOUNT_DISABLED_MESSAGE, action: 'clearCaptchaAndRefresh' };
    case 110004:
      return { message: formatLockedMessage(error.message), action: 'clearCaptchaAndRefresh' };
    case 110005:
      return { message: RATE_LIMITED_MESSAGE, action: 'preserveAll' };
    case 100007:
      return { message: SERVICE_BUSY_MESSAGE, action: 'preserveAll' };
    case 100500:
      return { message: INTERNAL_ERROR_MESSAGE, action: 'preserveAll' };
    default:
      return {
        message: error.message || INTERNAL_ERROR_MESSAGE,
        action: 'preserveAll',
      };
  }
}

function formatLockedMessage(serverMessage: string): string {
  const match = /剩余\s*(\d+)\s*分钟/.exec(serverMessage);
  if (match?.[1]) {
    return `账号已锁定，剩余 ${match[1]} 分钟，请稍后再试。`;
  }
  return serverMessage || '账号已锁定，请稍后再试。';
}
