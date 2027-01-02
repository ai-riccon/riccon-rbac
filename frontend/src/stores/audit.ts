import { defineStore } from 'pinia';

import {
  exportLoginLogs,
  exportOperationLogs,
  getLoginLogs,
  getOperationLogs,
  viewFullAuditAccounts,
  type AuditLogType,
  type LoginLogItem,
  type OperationLogItem,
  type FullAccountResult,
} from '@/api/audit';
import { isBusinessError } from '@/api/http';
import {
  mapFullAccountError,
  mapQueryError,
} from '@/views/audit/auditFormat';
import {
  EXPORT_SUCCESS_NOTICE,
  buildLoginExportPayload,
  buildOperationExportPayload,
  downloadExportFile,
  mapExportError,
} from '@/views/audit/auditExport';
import {
  buildLoginQuery,
  buildOperationQuery,
  defaultLoginFilters,
  defaultOperationFilters,
  defaultPagingState,
  normalizePageSize,
  type AuditTab,
  type LoginFilters,
  type OperationFilters,
  type PagingState,
} from '@/views/audit/auditQuery';

export type { AuditTab, LoginFilters, OperationFilters } from '@/views/audit/auditQuery';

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
  exportOpen: boolean;
  exportTab: AuditTab;
  exportLoading: boolean;
  exportError: string;
  exportErrorCode: number | null;
  exportNotice: string;
  exportSeq: number;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const DEFAULT_FULL_ACCOUNT_INFO = '完整账号已显示；本次查看已记录操作审计（操作类型：查看完整信息）。';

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
    exportOpen: false,
    exportTab: 'operation',
    exportLoading: false,
    exportError: '',
    exportErrorCode: null,
    exportNotice: '',
    exportSeq: 0,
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
    openExportDialog(tab: AuditTab): void {
      this.exportSeq += 1;
      this.exportOpen = true;
      this.exportTab = tab;
      this.exportLoading = false;
      this.exportError = '';
      this.exportErrorCode = null;
    },
    closeExportDialog(): void {
      if (this.exportLoading) {
        return;
      }
      this.exportSeq += 1;
      this.exportOpen = false;
      this.exportLoading = false;
      this.exportError = '';
      this.exportErrorCode = null;
    },
    clearExportNotice(): void {
      this.exportNotice = '';
    },
    async confirmExport(): Promise<void> {
      if (this.exportLoading) {
        return;
      }
      const seq = this.exportSeq + 1;
      this.exportSeq = seq;
      this.exportLoading = true;
      this.exportError = '';
      this.exportErrorCode = null;
      try {
        const result = this.exportTab === 'operation'
          ? await exportOperationLogs(buildOperationExportPayload(this.operation.filters))
          : await exportLoginLogs(buildLoginExportPayload(this.login.filters));
        if (seq !== this.exportSeq) {
          return;
        }
        downloadExportFile(result.blob, result.fileName);
        this.exportLoading = false;
        this.exportOpen = false;
        this.exportNotice = EXPORT_SUCCESS_NOTICE;
      } catch (error) {
        if (seq !== this.exportSeq) {
          return;
        }
        const code = errorCodeOf(error);
        this.exportLoading = false;
        this.exportErrorCode = code;
        this.exportError = code === -1
          ? mapExportError(code)
          : mapExportError(code, errorMessageOf(error));
      }
    },
  },
});
