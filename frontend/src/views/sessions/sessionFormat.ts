export const ONLINE_SESSIONS_LOAD_BUSY_MESSAGE =
  '在线会话加载失败：认证依赖暂时不可用，请稍后重试。';
export const ONLINE_SESSIONS_LOAD_DEFAULT_MESSAGE =
  '在线会话加载失败：无法获取活跃会话，请稍后重试；若持续失败请联系管理员。';
export const ONLINE_SESSIONS_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少在线会话查询权限（sys:session:list）。';
export const OFFSET_LIMIT_MESSAGE = '分页偏移量超出上限，请缩小筛选范围或减少每页条数。';
export const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

const MAX_FILTER_LENGTH = 64;
const MAX_OFFSET = 10000;

/**
 * 将接口时间统一按 UTC+8 展示为 YYYY-MM-DD HH:mm:ss，空值显示「—」，非法值原样返回。
 */
export function formatUtc8DateTime(value: string): string {
  if (!value) {
    return '—';
  }
  const timestamp = Date.parse(value);
  if (Number.isNaN(timestamp)) {
    return value;
  }
  const shifted = new Date(timestamp + 8 * 60 * 60 * 1000);
  return shifted.toISOString().slice(0, 19).replace('T', ' ');
}

export interface FilterLengthErrors {
  loginAccountError?: string;
  sourceIpError?: string;
}

export function validateFilterLengths(loginAccount: string, sourceIp: string): FilterLengthErrors {
  const errors: FilterLengthErrors = {};
  if (loginAccount.trim().length > MAX_FILTER_LENGTH) {
    errors.loginAccountError = '登录账号长度不能超过 64 个字符。';
  }
  if (sourceIp.trim().length > MAX_FILTER_LENGTH) {
    errors.sourceIpError = '来源地址长度不能超过 64 个字符。';
  }
  return errors;
}

export function isOffsetAllowed(pageNum: number, pageSize: number): boolean {
  if (!Number.isInteger(pageNum) || !Number.isInteger(pageSize) || pageNum < 1 || pageSize < 1) {
    return false;
  }
  return (pageNum - 1) * pageSize <= MAX_OFFSET;
}

export function mapOnlineSessionsLoadError(errorCode: number | null): string {
  if (errorCode === 100003) {
    return ONLINE_SESSIONS_FORBIDDEN_MESSAGE;
  }
  if (errorCode === 100007) {
    return ONLINE_SESSIONS_LOAD_BUSY_MESSAGE;
  }
  if (errorCode === 100001) {
    return OFFSET_LIMIT_MESSAGE;
  }
  return ONLINE_SESSIONS_LOAD_DEFAULT_MESSAGE;
}

export function mapForceOfflineError(errorCode: number | null): string {
  switch (errorCode) {
    case 100003:
      return '无权限执行该操作。';
    case 100004:
      return '该用户已不在线，列表已刷新。';
    case 100005:
      return '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请刷新列表确认最新状态，或稍后重试。';
    case 100006:
      return '请求参数与上次提交不一致，请关闭后重新操作。';
    case 100007:
      return '系统繁忙，请稍后重试。';
    case 100500:
      return '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
    case -1:
      return NETWORK_ERROR_MESSAGE;
    default:
      return '强制下线失败，目标会话未变更。请稍后重试。';
  }
}
