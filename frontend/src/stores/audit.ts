import { defineStore } from 'pinia';

import {
  getLoginLogs,
  getOperationLogs,
  viewFullAuditAccounts,
  type AuditLoginEventType,
  type AuditLogType,
  type AuditModuleType,
  type AuditOperationType,
  type AuditResultStatus,
  type LoginLogItem,
  type LoginLogQuery,
  type OperationLogItem,
  type OperationLogQuery,
  type FullAccountResult,
} from '@/api/audit';
import { isBusinessError } from '@/api/http';
import {
  mapFullAccountError,
  mapQueryError,
  toIsoWithOffset,
} from '@/views/audit/auditFormat';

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

interface TabPagingState {
  list: never[];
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

type PagingState = Omit<TabPagingState, 'list'>;

interface OperationState extends PagingState {
  list: OperationLogItem[];
  filters: OperationFilters;
  detail: OperationLogItem | null;
}

interface LoginState extends PagingState {
  list: LoginLogItem[];
  filters: LoginFilters;
  detail: LoginLogItem | null;
}

interface AuditState {
  activeTab: AuditTab;
  operation: OperationState;
  login: LoginState;
  fullAccountOpen: boolean;
  fullAccountLoading: boolean;
  fullAccountData: FullAccountResult | null;
  fullAccountError: string;
  fullAccountErrorCode: number | null;
  fullAccountInfo: string;
  fullAccountSeq: number;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const DEFAULT_FULL_ACCOUNT_INFO = '完整账号已显示；本次查看已记录操作审计（操作类型：查看完整信息）。';
const PAGE_SIZE_OPTIONS = new Set([10, 20, 50, 100, 200]);

function defaultOperationFilters(): OperationFilters {
  return {
    startTime: '',
    endTime: '',
    operatorAccount: '',
    moduleType: 'ALL',
    operationType: 'ALL',
    resultStatus: 'ALL',
  };
}

function defaultLoginFilters(): LoginFilters {
  return {
    startTime: '',
    endTime: '',
    loginAccount: '',
    sourceIp: '',
    eventType: 'ALL',
    resultStatus: 'ALL',
  };
}

function defaultPagingState(): PagingState {
  return {
    total: 0, totalCapped: false, nextCursor: null, pageNum: 1, pageSize: 20,
    cursorMode: false, cursor: null, cursorHistory: [], loading: false, initializing: true,
    ready: false, requestSeq: 0, errorCode: null, errorMessage: '',
  };
}

function defaultOperationState(): OperationState {
  return { ...defaultPagingState(), filters: defaultOperationFilters(), list: [], detail: null };
}

function defaultLoginState(): LoginState {
  return { ...defaultPagingState(), filters: defaultLoginFilters(), list: [], detail: null };
}

function errorCodeOf(error: unknown): number {
  return isBusinessError(error) ? error.code : -1;
}

function errorMessageOf(error: unknown): string {
  if (isBusinessError(error)) {
    return error.message;
  }
  return error instanceof Error && error.message ? error.message : NETWORK_ERROR_MESSAGE;
}

function normalizePageSize(size: number): number {
  return PAGE_SIZE_OPTIONS.has(size) ? size : 20;
}

function buildOperationQuery(state: OperationState): OperationLogQuery {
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

function buildLoginQuery(state: LoginState): LoginLogQuery {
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

export const useAuditStore = defineStore('audit', {
  state: (): AuditState => ({
    activeTab: 'operation',
    operation: defaultOperationState(),
    login: defaultLoginState(),
    fullAccountOpen: false,
    fullAccountLoading: false,
    fullAccountData: null,
    fullAccountError: '',
    fullAccountErrorCode: null,
    fullAccountInfo: '',
    fullAccountSeq: 0,
  }),
  getters: {
    isOperationForbidden(state): boolean {
      return state.operation.errorCode === 100003;
    },
    isLoginForbidden(state): boolean {
      return state.login.errorCode === 100003;
    },
  },
  actions: {
    setActiveTab(tab: AuditTab): void {
      this.activeTab = tab;
    },
    setOperationFilters(next: Partial<OperationFilters>): void {
      this.operation.filters = { ...this.operation.filters, ...next };
    },
    clearOperationFilters(): void {
      this.operation.filters = defaultOperationFilters();
    },
    setLoginFilters(next: Partial<LoginFilters>): void {
      this.login.filters = { ...this.login.filters, ...next };
    },
    clearLoginFilters(): void {
      this.login.filters = defaultLoginFilters();
    },
    async ensureOperationLogs(): Promise<void> {
      if (!this.operation.ready && !this.operation.loading) {
        await this.loadOperationLogs();
      }
    },
    async ensureLoginLogs(): Promise<void> {
      if (!this.login.ready && !this.login.loading) {
        await this.loadLoginLogs();
      }
    },
    async loadOperationLogs(): Promise<void> {
      const requestId = this.operation.requestSeq + 1;
      this.operation.requestSeq = requestId;
      this.operation.loading = true;
      this.operation.errorCode = null;
      this.operation.errorMessage = '';
      try {
        const result = await getOperationLogs(buildOperationQuery(this.operation));
        if (requestId !== this.operation.requestSeq) {
          return;
        }
        this.operation.list = result.list;
        this.operation.total = result.total;
        this.operation.totalCapped = result.totalCapped;
        this.operation.nextCursor = result.nextCursor;
      } catch (error) {
        if (requestId !== this.operation.requestSeq) {
          return;
        }
        this.operation.list = [];
        this.operation.total = 0;
        this.operation.nextCursor = null;
        const code = errorCodeOf(error);
        this.operation.errorCode = code;
        this.operation.errorMessage = code === -1
          ? errorMessageOf(error)
          : mapQueryError(code, errorMessageOf(error));
      } finally {
        if (requestId === this.operation.requestSeq) {
          this.operation.loading = false;
          this.operation.initializing = false;
          this.operation.ready = true;
        }
      }
    },
    async queryOperationLogs(): Promise<void> {
      this.operation.pageNum = 1;
      this.operation.cursorMode = false;
      this.operation.cursor = null;
      this.operation.cursorHistory = [];
      await this.loadOperationLogs();
    },
    async setOperationPage(pageNum: number): Promise<void> {
      this.operation.pageNum = Math.max(1, pageNum);
      this.operation.cursorMode = false;
      this.operation.cursor = null;
      this.operation.cursorHistory = [];
      await this.loadOperationLogs();
    },
    async setOperationPageSize(pageSize: number): Promise<void> {
      this.operation.pageSize = normalizePageSize(pageSize);
      this.operation.pageNum = 1;
      this.operation.cursorMode = false;
      this.operation.cursor = null;
      this.operation.cursorHistory = [];
      await this.loadOperationLogs();
    },
    async nextOperationPage(): Promise<void> {
      if (this.operation.cursorMode) {
        if (!this.operation.nextCursor) {
          return;
        }
        if (this.operation.cursor) {
          this.operation.cursorHistory = [...this.operation.cursorHistory, this.operation.cursor];
        }
        this.operation.cursor = this.operation.nextCursor;
      } else {
        const nextOffset = this.operation.pageNum * this.operation.pageSize;
        if (this.operation.totalCapped || nextOffset > 10000) {
          if (!this.operation.nextCursor) {
            return;
          }
          this.operation.cursorMode = true;
          this.operation.cursor = this.operation.nextCursor;
          this.operation.cursorHistory = [];
        } else {
          if (!this.operation.nextCursor) {
            return;
          }
          this.operation.pageNum += 1;
        }
      }
      await this.loadOperationLogs();
    },
    async prevOperationCursorPage(): Promise<void> {
      if (!this.operation.cursorMode || this.operation.cursorHistory.length === 0) {
        return;
      }
      const history = [...this.operation.cursorHistory];
      this.operation.cursor = history.pop() ?? null;
      this.operation.cursorHistory = history;
      await this.loadOperationLogs();
    },
    async resetOperationPaging(): Promise<void> {
      this.operation.pageNum = 1;
      this.operation.cursorMode = false;
      this.operation.cursor = null;
      this.operation.cursorHistory = [];
      await this.loadOperationLogs();
    },
    async loadLoginLogs(): Promise<void> {
      const requestId = this.login.requestSeq + 1;
      this.login.requestSeq = requestId;
      this.login.loading = true;
      this.login.errorCode = null;
      this.login.errorMessage = '';
      try {
        const result = await getLoginLogs(buildLoginQuery(this.login));
        if (requestId !== this.login.requestSeq) {
          return;
        }
        this.login.list = result.list;
        this.login.total = result.total;
        this.login.totalCapped = result.totalCapped;
        this.login.nextCursor = result.nextCursor;
      } catch (error) {
        if (requestId !== this.login.requestSeq) {
          return;
        }
        this.login.list = [];
        this.login.total = 0;
        this.login.nextCursor = null;
        const code = errorCodeOf(error);
        this.login.errorCode = code;
        this.login.errorMessage = code === -1
          ? errorMessageOf(error)
          : mapQueryError(code, errorMessageOf(error));
      } finally {
        if (requestId === this.login.requestSeq) {
          this.login.loading = false;
          this.login.initializing = false;
          this.login.ready = true;
        }
      }
    },
    async queryLoginLogs(): Promise<void> {
      this.login.pageNum = 1;
      this.login.cursorMode = false;
      this.login.cursor = null;
      this.login.cursorHistory = [];
      await this.loadLoginLogs();
    },
    async setLoginPage(pageNum: number): Promise<void> {
      this.login.pageNum = Math.max(1, pageNum);
      this.login.cursorMode = false;
      this.login.cursor = null;
      this.login.cursorHistory = [];
      await this.loadLoginLogs();
    },
    async setLoginPageSize(pageSize: number): Promise<void> {
      this.login.pageSize = normalizePageSize(pageSize);
      this.login.pageNum = 1;
      this.login.cursorMode = false;
      this.login.cursor = null;
      this.login.cursorHistory = [];
      await this.loadLoginLogs();
    },
    async nextLoginPage(): Promise<void> {
      if (this.login.cursorMode) {
        if (!this.login.nextCursor) {
          return;
        }
        if (this.login.cursor) {
          this.login.cursorHistory = [...this.login.cursorHistory, this.login.cursor];
        }
        this.login.cursor = this.login.nextCursor;
      } else {
        const nextOffset = this.login.pageNum * this.login.pageSize;
        if (this.login.totalCapped || nextOffset > 10000) {
          if (!this.login.nextCursor) {
            return;
          }
          this.login.cursorMode = true;
          this.login.cursor = this.login.nextCursor;
          this.login.cursorHistory = [];
        } else {
          if (!this.login.nextCursor) {
            return;
          }
          this.login.pageNum += 1;
        }
      }
      await this.loadLoginLogs();
    },
    async prevLoginCursorPage(): Promise<void> {
      if (!this.login.cursorMode || this.login.cursorHistory.length === 0) {
        return;
      }
      const history = [...this.login.cursorHistory];
      this.login.cursor = history.pop() ?? null;
      this.login.cursorHistory = history;
      await this.loadLoginLogs();
    },
    async resetLoginPaging(): Promise<void> {
      this.login.pageNum = 1;
      this.login.cursorMode = false;
      this.login.cursor = null;
      this.login.cursorHistory = [];
      await this.loadLoginLogs();
    },
    openOperationDetail(item: OperationLogItem): void {
      this.operation.detail = item;
    },
    closeOperationDetail(): void {
      this.operation.detail = null;
    },
    openLoginDetail(item: LoginLogItem): void {
      this.login.detail = item;
    },
    closeLoginDetail(): void {
      this.login.detail = null;
    },
    async openFullAccount(logType: AuditLogType, logId: string, operateTime: string): Promise<void> {
      const seq = this.fullAccountSeq + 1;
      this.fullAccountSeq = seq;
      this.fullAccountOpen = true;
      this.fullAccountLoading = true;
      this.fullAccountData = null;
      this.fullAccountError = '';
      this.fullAccountErrorCode = null;
      this.fullAccountInfo = '';
      try {
        const result = await viewFullAuditAccounts({ logType, logId, operateTime });
        if (seq !== this.fullAccountSeq) {
          return;
        }
        this.fullAccountData = result;
        this.fullAccountInfo = DEFAULT_FULL_ACCOUNT_INFO;
      } catch (error) {
        if (seq !== this.fullAccountSeq) {
          return;
        }
        const code = errorCodeOf(error);
        this.fullAccountErrorCode = code;
        this.fullAccountError = code === -1
          ? mapFullAccountError(code)
          : mapFullAccountError(code, errorMessageOf(error));
      } finally {
        if (seq === this.fullAccountSeq) {
          this.fullAccountLoading = false;
        }
      }
    },
    closeFullAccount(): void {
      this.fullAccountSeq += 1;
      this.fullAccountOpen = false;
      this.fullAccountLoading = false;
      this.fullAccountData = null;
      this.fullAccountError = '';
      this.fullAccountErrorCode = null;
      this.fullAccountInfo = '';
    },
  },
});
