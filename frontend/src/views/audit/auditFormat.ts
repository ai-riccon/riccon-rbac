import type {
  AuditLoginEventType,
  AuditLogType,
  AuditModuleType,
  AuditOperationType,
  AuditResultStatus,
  AuditTargetType,
} from '@/api/audit';

export const MODULE_LABELS: Record<AuditModuleType, string> = {
  AUTH: '认证与会话',
  USER: '用户管理',
  ROLE: '角色管理',
  MENU: '菜单管理',
  DEPT: '部门管理',
  CONFIG: '系统配置',
  AUDIT: '审计日志',
};

export const OPERATION_LABELS: Record<AuditOperationType, string> = {
  CREATE: '新增',
  UPDATE: '修改',
  DELETE: '删除',
  ENABLE: '启用',
  DISABLE: '停用',
  ASSIGN_PERMISSION: '分配权限',
  UPDATE_DATA_SCOPE: '配置数据范围',
  RESET_PASSWORD: '重置密码',
  UPDATE_SECURITY_POLICY: '修改安全策略',
  FORCE_LOGOUT: '强制下线',
  CHANGE_PASSWORD: '修改密码',
  VIEW_FULL_INFO: '查看完整信息',
  EXPORT: '导出',
};

export const TARGET_LABELS: Record<AuditTargetType, string> = {
  USER: '用户',
  ROLE: '角色',
  MENU: '菜单',
  DEPT: '部门',
  DICT_TYPE: '字典类型',
  DICT_ITEM: '字典项',
  PARAM: '参数',
  SECURITY_POLICY: '安全策略',
  AUDIT_LOG: '审计日志',
  SESSION: '在线会话',
};

export const EVENT_TYPE_LABELS: Record<AuditLoginEventType, string> = {
  LOGIN_SUCCESS: '登录成功',
  LOGIN_FAILURE: '登录失败',
  LOGOUT: '退出登录',
  FORCE_LOGOUT: '强制下线',
};

export const RESULT_LABELS: Record<AuditResultStatus, string> = {
  SUCCESS: '成功',
  FAILURE: '失败',
};

export const LOG_TYPE_LABELS: Record<AuditLogType, string> = {
  OPERATION_LOG: '操作审计',
  LOGIN_LOG: '登录日志',
};

export const MODULE_OPTIONS = Object.keys(MODULE_LABELS) as AuditModuleType[];
export const OPERATION_OPTIONS = Object.keys(OPERATION_LABELS) as AuditOperationType[];
export const TARGET_OPTIONS = Object.keys(TARGET_LABELS) as AuditTargetType[];
export const EVENT_TYPE_OPTIONS = Object.keys(EVENT_TYPE_LABELS) as AuditLoginEventType[];
export const RESULT_OPTIONS = Object.keys(RESULT_LABELS) as AuditResultStatus[];

const UTC8_OFFSET_MS = 8 * 60 * 60 * 1000;
const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

/** 将接口时间按 UTC+8 展示为 YYYY-MM-DD HH:mm:ss，空值或非法值显示 —。 */
export function formatAuditTime(value: string): string {
  if (!value) {
    return '—';
  }
  const parsed = Date.parse(value);
  if (!Number.isFinite(parsed)) {
    return '—';
  }
  return new Date(parsed + UTC8_OFFSET_MS).toISOString().slice(0, 19).replace('T', ' ');
}

/** 将 datetime-local 输入转换为带 +08:00 偏移的 ISO 8601 请求值。 */
export function toIsoWithOffset(localValue: string): string | undefined {
  const trimmed = localValue.trim();
  if (!trimmed) {
    return undefined;
  }
  if (/[zZ]|[+-]\d{2}:\d{2}$/.test(trimmed)) {
    return trimmed;
  }
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(trimmed)) {
    return `${trimmed}:00+08:00`;
  }
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$/.test(trimmed)) {
    return `${trimmed}+08:00`;
  }
  return trimmed;
}

function localToEpochMillis(localValue: string): number {
  const iso = toIsoWithOffset(localValue);
  return iso ? Date.parse(iso) : Number.NaN;
}

/** 查询时间范围校验：仅同时提供开始与结束时间且结束不晚于开始时非法，单边允许。 */
export function validateQueryTimeRange(startTime: string, endTime: string): string | null {
  if (!startTime.trim() || !endTime.trim()) {
    return null;
  }
  const start = localToEpochMillis(startTime);
  const end = localToEpochMillis(endTime);
  if (!Number.isFinite(start) || !Number.isFinite(end) || end <= start) {
    return '时间范围不合法：结束时间必须晚于开始时间。';
  }
  return null;
}

/** 按接口错误码映射审计查询列表文案。 */
export function mapQueryError(code: number, message: string): string {
  if (code === 170001) {
    return '时间范围不合法：结束时间必须晚于开始时间。';
  }
  if (code === 170002) {
    return '分页参数不合法或游标已失效，请回到第 1 页重新查询。';
  }
  if (code === 100003) {
    return '无权限执行该操作。';
  }
  if (code === 100007) {
    return '系统繁忙，请稍后重试。';
  }
  if (code === 100500) {
    return '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
  }
  if (code === 100001) {
    return message.trim() || '请求参数不合法，请检查输入后重试。';
  }
  return message.trim() || '操作审计加载失败。请稍后重试；若持续失败请联系管理员。';
}

/** 按接口错误码映射完整账号查看弹窗文案。 */
export function mapFullAccountError(code: number, message = ''): string {
  if (code === 100002) {
    return '会话已过期或已失效，请重新登录。';
  }
  if (code === 100003) {
    return '无权限查看完整账号，本次尝试将记录失败操作审计。';
  }
  if (code === 100004) {
    return '未找到对应日志，可能已超出在线查询范围。';
  }
  if (code === 100008) {
    return '操作审计记录写入失败，未返回完整账号，请稍后重试。';
  }
  if (code === 100001) {
    return message.trim() || '请求参数不合法，请检查输入后重试。';
  }
  if (code === -1) {
    return NETWORK_ERROR_MESSAGE;
  }
  return message.trim() || '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
}

/** 目标对象为用户时按服务端返回值展示，空值显示 —。 */
export function displayOrDash(value: string): string {
  return value === '' ? '—' : value;
}

/** 判断审计查询对象是否存在已选筛选条件。 */
export function hasOperationFilters(filters: {
  startTime: string;
  endTime: string;
  operatorAccount: string;
  moduleType: string;
  operationType: string;
  resultStatus: string;
}): boolean {
  return Boolean(
    filters.startTime.trim()
    || filters.endTime.trim()
    || filters.operatorAccount.trim()
    || filters.moduleType !== 'ALL'
    || filters.operationType !== 'ALL'
    || filters.resultStatus !== 'ALL',
  );
}

/** 判断登录日志筛选对象是否存在已选筛选条件。 */
export function hasLoginFilters(filters: {
  startTime: string;
  endTime: string;
  loginAccount: string;
  sourceIp: string;
  eventType: string;
  resultStatus: string;
}): boolean {
  return Boolean(
    filters.startTime.trim()
    || filters.endTime.trim()
    || filters.loginAccount.trim()
    || filters.sourceIp.trim()
    || filters.eventType !== 'ALL'
    || filters.resultStatus !== 'ALL',
  );
}
