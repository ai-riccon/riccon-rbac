import type { UserEnableStatus } from '@/api/user';

export const USER_SORT_DESCRIPTION = '排序：创建时间降序';
export const USER_READONLY_BANNER =
  '只读模式：当前账号仅可查看用户列表，新增、编辑、启停、重置密码与删除入口已隐藏。';
export const USER_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少用户管理查询权限（sys:user:list），如需访问请联系管理员授权。';
export const USER_LOAD_FAILED_MESSAGE = '用户列表加载失败。请检查网络连接，或稍后重试。';
export const USER_REPLAY_MESSAGE = '请求已处理并重放首次响应，本次未重复执行操作。';
export const USER_PARTIAL_DEPT_MESSAGE =
  '部分数据加载失败：归属部门选项暂不可用，已显示用户列表。';
export const USER_INITIAL_ADMIN_REASON = '初始超级管理员不可停用、不可删除';
export const USER_CURRENT_USER_DELETE_REASON = '当前登录用户不可删除';

const ERROR_MESSAGES: Record<number, string> = {
  100001: '请求参数不合法，请检查输入后重试。',
  100003: '无权限执行该操作。',
  100004: '目标资源不存在或已被删除，请刷新列表后重试。',
  100006: '请求参数与上次提交不一致，请关闭后重新操作。',
  100007: '系统繁忙，请稍后重试。',
  100008: '操作审计记录写入失败，操作未完成，请稍后重试。',
  100500: '服务暂时不可用，请稍后重试；若持续出现请联系管理员。',
  110008: '密码长度不满足要求',
  110009: '密码长度超出上限',
  110010: '密码字符类别数量不足',
  120001: '登录账号已存在，请更换后重试。',
  120002: '登录账号创建后不可修改。',
  120003: '初始超级管理员不可停用。',
  120004: '初始超级管理员不可删除。',
  120005: '当前登录用户不可删除。',
  120006: '请选择归属部门。',
  120007: '归属部门不存在，请重新选择。',
  120008: '角色已停用，不可分配。',
  120009: '角色不存在，请重新选择。',
};

export function userStatusLabel(status: UserEnableStatus): string {
  return status === 'ENABLED' ? '启用' : '停用';
}

export function userErrorMessage(code: number, fallback?: string): string {
  return ERROR_MESSAGES[code] ?? fallback ?? '操作失败，请稍后重试。';
}

export function mapUserLoadError(code: number | null): string {
  if (code === null) {
    return '';
  }
  if (code === 100003) {
    return USER_FORBIDDEN_MESSAGE;
  }
  if (code === 100007) {
    return '系统繁忙，请稍后重试。';
  }
  return USER_LOAD_FAILED_MESSAGE;
}

export interface UserWriteErrorOptions {
  hasVersion?: boolean;
  hasInput?: boolean;
}

export function mapUserWriteError(
  code: number,
  options: UserWriteErrorOptions,
): { message: string; field?: string } {
  if (code === 100005) {
    if (options.hasVersion) {
      return {
        message: '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
      };
    }
    if (options.hasInput) {
      return {
        message: '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。',
      };
    }
    return {
      message: '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请刷新列表确认最新状态，或稍后重试。',
    };
  }
  if (code === 120001) {
    return { message: userErrorMessage(code), field: 'loginAccount' };
  }
  if (code === 120006 || code === 120007) {
    return { message: userErrorMessage(code), field: 'deptId' };
  }
  if (code === 120008 || code === 120009) {
    return { message: userErrorMessage(code), field: 'roleIds' };
  }
  if (code === 110008 || code === 110009 || code === 110010) {
    return { message: userErrorMessage(code), field: 'password' };
  }
  return { message: userErrorMessage(code) };
}

export function formatUserTime(value: string): string {
  if (!value) {
    return '—';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

export function totalPages(total: number, pageSize: number): number {
  return Math.max(1, Math.ceil(total / Math.max(1, pageSize)));
}
