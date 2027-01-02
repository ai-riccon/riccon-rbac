import type {
  AuditLoginEventType,
  AuditModuleType,
  AuditOperationType,
  AuditResultStatus,
  LoginLogQuery,
  OperationLogQuery,
} from '@/api/audit';
import { toIsoWithOffset } from '@/views/audit/auditFormat';

export type AuditTab = 'operation' | 'login';

export interface OperationFilters {
  startTime: string;
  endTime: string;
  operatorAccount: string;
  moduleType: 'ALL' | AuditModuleType;
  operationType: 'ALL' | AuditOperationType;
  resultStatus: 'ALL' | AuditResultStatus;
}

export interface LoginFilters {
  startTime: string;
  endTime: string;
  loginAccount: string;
  sourceIp: string;
  eventType: 'ALL' | AuditLoginEventType;
  resultStatus: 'ALL' | AuditResultStatus;
}

export interface PagingState {
  total: number;
  totalCapped: boolean;
  nextCursor: string | null;
  pageNum: number;
  pageSize: number;
  cursorMode: boolean;
  cursor: string | null;
  cursorHistory: string[];
  loading: boolean;
  initializing: boolean;
  ready: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
}

interface OperationQueryState {
  filters: OperationFilters;
  pageSize: number;
  cursorMode: boolean;
  pageNum: number;
  cursor: string | null;
}

interface LoginQueryState {
  filters: LoginFilters;
  pageSize: number;
  cursorMode: boolean;
  pageNum: number;
  cursor: string | null;
}

export const PAGE_SIZE_OPTIONS = new Set([10, 20, 50, 100, 200]);

export function defaultOperationFilters(): OperationFilters {
  return {
    startTime: '',
    endTime: '',
    operatorAccount: '',
    moduleType: 'ALL',
    operationType: 'ALL',
    resultStatus: 'ALL',
  };
}

export function defaultLoginFilters(): LoginFilters {
  return {
    startTime: '',
    endTime: '',
    loginAccount: '',
    sourceIp: '',
    eventType: 'ALL',
    resultStatus: 'ALL',
  };
}

export function defaultPagingState(): PagingState {
  return {
    total: 0, totalCapped: false, nextCursor: null, pageNum: 1, pageSize: 20,
    cursorMode: false, cursor: null, cursorHistory: [], loading: false, initializing: true,
    ready: false, requestSeq: 0, errorCode: null, errorMessage: '',
  };
}

export function normalizePageSize(size: number): number {
  return PAGE_SIZE_OPTIONS.has(size) ? size : 20;
}

export function buildOperationQuery(state: OperationQueryState): OperationLogQuery {
  const filters = state.filters;
  const query: OperationLogQuery = {
    startTime: toIsoWithOffset(filters.startTime),
    endTime: toIsoWithOffset(filters.endTime),
    operatorAccount: filters.operatorAccount.trim() || undefined,
    moduleType: filters.moduleType === 'ALL' ? undefined : filters.moduleType,
    operationType: filters.operationType === 'ALL' ? undefined : filters.operationType,
    resultStatus: filters.resultStatus === 'ALL' ? undefined : filters.resultStatus,
    pageSize: state.pageSize,
  };
  if (state.cursorMode && state.cursor) {
    query.cursor = state.cursor;
  } else {
    query.pageNum = state.pageNum;
  }
  return query;
}

export function buildLoginQuery(state: LoginQueryState): LoginLogQuery {
  const filters = state.filters;
  const query: LoginLogQuery = {
    startTime: toIsoWithOffset(filters.startTime),
    endTime: toIsoWithOffset(filters.endTime),
    loginAccount: filters.loginAccount.trim() || undefined,
    sourceIp: filters.sourceIp.trim() || undefined,
    eventType: filters.eventType === 'ALL' ? undefined : filters.eventType,
    resultStatus: filters.resultStatus === 'ALL' ? undefined : filters.resultStatus,
    pageSize: state.pageSize,
  };
  if (state.cursorMode && state.cursor) {
    query.cursor = state.cursor;
  } else {
    query.pageNum = state.pageNum;
  }
  return query;
}
