import type {
  LoginLogExportRequest,
  OperationLogExportRequest,
} from '@/api/audit';
import type { AuditTab, LoginFilters, OperationFilters } from '@/views/audit/auditQuery';
import {
  EVENT_TYPE_LABELS,
  MODULE_LABELS,
  OPERATION_LABELS,
  RESULT_LABELS,
  toIsoWithOffset,
} from '@/views/audit/auditFormat';

export interface ExportTimeRangeError {
  message: string;
  startInvalid: boolean;
  endInvalid: boolean;
}

export const EXPORT_DEFAULT_SUMMARY = '未设置筛选条件：导出当前全部在线保留期内的记录';
export const EXPORT_PROGRESS_TEXT = '正在按筛选条件查询并流式生成文件，耗时取决于记录数量，请勿关闭页面。';
export const EXPORT_SUCCESS_NOTICE = '导出已开始，文件将自动下载；已记录导出审计。';
const SINGLE_TIME_MESSAGE = '开始时间与结束时间必须同时提供或同时省略。';
const INVALID_RANGE_MESSAGE = '时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。';
const MAX_EXPORT_SPAN_MS = 366 * 24 * 60 * 60 * 1000;

export function buildOperationExportPayload(filters: OperationFilters): OperationLogExportRequest {
  const payload: OperationLogExportRequest = {};
  const startTime = toIsoWithOffset(filters.startTime);
  const endTime = toIsoWithOffset(filters.endTime);
  if (startTime) {
    payload.startTime = startTime;
  }
  if (endTime) {
    payload.endTime = endTime;
  }
  const operatorAccount = filters.operatorAccount.trim();
  if (operatorAccount) {
    payload.operatorAccount = operatorAccount;
  }
  if (filters.moduleType !== 'ALL') {
    payload.moduleType = filters.moduleType;
  }
  if (filters.operationType !== 'ALL') {
    payload.operationType = filters.operationType;
  }
  if (filters.resultStatus !== 'ALL') {
    payload.resultStatus = filters.resultStatus;
  }
  return payload;
}

export function buildLoginExportPayload(filters: LoginFilters): LoginLogExportRequest {
  const payload: LoginLogExportRequest = {};
  const startTime = toIsoWithOffset(filters.startTime);
  const endTime = toIsoWithOffset(filters.endTime);
  if (startTime) {
    payload.startTime = startTime;
  }
  if (endTime) {
    payload.endTime = endTime;
  }
  const loginAccount = filters.loginAccount.trim();
  if (loginAccount) {
    payload.loginAccount = loginAccount;
  }
  const sourceIp = filters.sourceIp.trim();
  if (sourceIp) {
    payload.sourceIp = sourceIp;
  }
  if (filters.eventType !== 'ALL') {
    payload.eventType = filters.eventType;
  }
  if (filters.resultStatus !== 'ALL') {
    payload.resultStatus = filters.resultStatus;
  }
  return payload;
}

export function operationExportSummary(filters: OperationFilters): string {
  const parts: string[] = [];
  if (filters.startTime.trim()) {
    parts.push(`开始时间：${filters.startTime.trim()}`);
  }
  if (filters.endTime.trim()) {
    parts.push(`结束时间：${filters.endTime.trim()}`);
  }
  if (filters.operatorAccount.trim()) {
    parts.push(`操作人账号：${filters.operatorAccount.trim()}`);
  }
  if (filters.moduleType !== 'ALL') {
    parts.push(`模块：${MODULE_LABELS[filters.moduleType]}`);
  }
  if (filters.operationType !== 'ALL') {
    parts.push(`操作类型：${OPERATION_LABELS[filters.operationType]}`);
  }
  if (filters.resultStatus !== 'ALL') {
    parts.push(`结果：${RESULT_LABELS[filters.resultStatus]}`);
  }
  return parts.length > 0 ? parts.join('；') : EXPORT_DEFAULT_SUMMARY;
}

export function loginExportSummary(filters: LoginFilters): string {
  const parts: string[] = [];
  if (filters.startTime.trim()) {
    parts.push(`开始时间：${filters.startTime.trim()}`);
  }
  if (filters.endTime.trim()) {
    parts.push(`结束时间：${filters.endTime.trim()}`);
  }
  if (filters.loginAccount.trim()) {
    parts.push(`登录账号：${filters.loginAccount.trim()}`);
  }
  if (filters.sourceIp.trim()) {
    parts.push(`来源地址：${filters.sourceIp.trim()}`);
  }
  if (filters.eventType !== 'ALL') {
    parts.push(`事件类型：${EVENT_TYPE_LABELS[filters.eventType]}`);
  }
  if (filters.resultStatus !== 'ALL') {
    parts.push(`结果：${RESULT_LABELS[filters.resultStatus]}`);
  }
  return parts.length > 0 ? parts.join('；') : EXPORT_DEFAULT_SUMMARY;
}

export function validateExportTimeRange(startTime: string, endTime: string): ExportTimeRangeError | null {
  const startProvided = Boolean(startTime.trim());
  const endProvided = Boolean(endTime.trim());
  if (startProvided !== endProvided) {
    return {
      message: SINGLE_TIME_MESSAGE,
      startInvalid: !startProvided,
      endInvalid: !endProvided,
    };
  }
  if (!startProvided && !endProvided) {
    return null;
  }
  const start = Date.parse(toIsoWithOffset(startTime) ?? '');
  const end = Date.parse(toIsoWithOffset(endTime) ?? '');
  if (
    !Number.isFinite(start)
    || !Number.isFinite(end)
    || end <= start
    || end - start > MAX_EXPORT_SPAN_MS
  ) {
    return { message: INVALID_RANGE_MESSAGE, startInvalid: true, endInvalid: true };
  }
  return null;
}

export function exportConfirmBody(tab: AuditTab, summary: string): string {
  const accountClause = tab === 'operation'
    ? '导出文件保留完整操作人账号'
    : '导出文件保留完整登录账号与强制下线操作人账号';
  return `将按当前筛选条件导出匹配的记录（CSV）：${summary}。${accountClause}；`
    + '开始导出即尝试写入导出成功审计，写入失败时不开始导出；'
    + '若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。';
}

export function mapExportError(code: number, message = ''): string {
  if (code === 170001) {
    return INVALID_RANGE_MESSAGE;
  }
  if (code === 170003) {
    return '导出失败，未生成文件。请稍后重试；如持续失败请联系管理员。';
  }
  if (code === 170004) {
    return '导出并发超限，请稍后重试。';
  }
  if (code === 100003) {
    return '无导出权限，未生成文件；本次尝试将记录失败操作审计。';
  }
  if (code === -1) {
    return '导出中断，文件可能不完整；系统将尝试追加失败审计，请重新导出。';
  }
  if (code === 100001) {
    return message.trim() || '请求参数不合法，请检查输入后重试。';
  }
  if (code === 100002) {
    return '会话已过期或已失效，请重新登录。';
  }
  if (code === 100007) {
    return '系统繁忙，请稍后重试。';
  }
  if (code === 100500) {
    return '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
  }
  return message.trim() || '导出失败，未生成文件。请稍后重试；如持续失败请联系管理员。';
}

/** 触发浏览器附件下载并立即释放对象 URL，不缓存导出结果。 */
export function downloadExportFile(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = fileName;
  anchor.style.display = 'none';
  document.body.appendChild(anchor);
  try {
    anchor.click();
  } finally {
    anchor.remove();
    URL.revokeObjectURL(url);
  }
}
