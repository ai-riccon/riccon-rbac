import { defineStore } from 'pinia';

import { forceOfflineUser, listOnlineSessions, type ForceOfflineResult, type OnlineSessionItem } from '@/api/auth-session';
import { createIdempotencyKey, isBusinessError } from '@/api/http';

export interface OnlineSessionFilters {
  loginAccount: string;
  sourceIp: string;
}

export interface PendingForceOffline {
  userId: string;
  loginAccount: string;
  idempotencyKey: string;
}

interface OnlineSessionState {
  items: OnlineSessionItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  filters: OnlineSessionFilters;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  forceOfflineSubmitting: boolean;
  pendingForceOffline: PendingForceOffline | null;
}

function normalizeFilter(value: string | undefined): string {
  return (value ?? '').trim();
}

export const useAuthSessionStore = defineStore('auth-session', {
  state: (): OnlineSessionState => ({
    items: [],
    total: 0,
    pageNum: 1,
    pageSize: 20,
    filters: { loginAccount: '', sourceIp: '' },
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    forceOfflineSubmitting: false,
    pendingForceOffline: null,
  }),
  getters: {
    hasPendingForceOfflineRetry(state): boolean {
      return state.pendingForceOffline !== null;
    },
    hasActiveFilters(state): boolean {
      return state.filters.loginAccount.length > 0 || state.filters.sourceIp.length > 0;
    },
  },
  actions: {
    async loadSessions(): Promise<void> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const page = await listOnlineSessions({
          loginAccount: this.filters.loginAccount || undefined,
          sourceIp: this.filters.sourceIp || undefined,
          pageNum: this.pageNum,
          pageSize: this.pageSize,
        });
        if (requestId !== this.requestSeq) {
          return;
        }
        this.items = page.list;
        this.total = page.total;
      } catch (error) {
        if (requestId !== this.requestSeq) {
          return;
        }
        this.items = [];
        this.total = 0;
        this.recordError(error);
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
        }
      }
    },
    recordError(error: unknown): void {
      if (isBusinessError(error)) {
        this.errorCode = error.code;
        this.errorMessage = error.message;
        return;
      }
      this.errorCode = -1;
      this.errorMessage = error instanceof Error ? error.message : '网络异常，未能完成请求。请检查网络后重试。';
    },
    async refresh(): Promise<void> {
      await this.loadSessions();
    },
    async query(nextFilters: Partial<OnlineSessionFilters>): Promise<void> {
      this.filters = {
        loginAccount: normalizeFilter(nextFilters.loginAccount ?? this.filters.loginAccount),
        sourceIp: normalizeFilter(nextFilters.sourceIp ?? this.filters.sourceIp),
      };
      this.pageNum = 1;
      await this.loadSessions();
    },
    async clearFilters(): Promise<void> {
      this.filters = { loginAccount: '', sourceIp: '' };
      this.pageNum = 1;
      await this.loadSessions();
    },
    async removeFilter(key: keyof OnlineSessionFilters): Promise<void> {
      this.filters = { ...this.filters, [key]: '' };
      this.pageNum = 1;
      await this.loadSessions();
    },
    async setPage(pageNum: number): Promise<void> {
      if (pageNum < 1) {
        return;
      }
      this.pageNum = pageNum;
      await this.loadSessions();
    },
    async setPageSize(pageSize: number): Promise<void> {
      if (pageSize < 1) {
        return;
      }
      this.pageSize = pageSize;
      this.pageNum = 1;
      await this.loadSessions();
    },
    async forceOffline(target: { userId: string; loginAccount: string }): Promise<ForceOfflineResult> {
      this.forceOfflineSubmitting = true;
      this.pendingForceOffline = {
        userId: target.userId,
        loginAccount: target.loginAccount,
        idempotencyKey: createIdempotencyKey(),
      };
      try {
        const result = await forceOfflineUser(
          { userId: target.userId },
          this.pendingForceOffline.idempotencyKey,
        );
        this.pendingForceOffline = null;
        return result;
      } catch (error) {
        if (!isBusinessError(error) || error.code !== -1) {
          this.pendingForceOffline = null;
        }
        throw error;
      } finally {
        this.forceOfflineSubmitting = false;
      }
    },
    async retryForceOffline(): Promise<ForceOfflineResult> {
      const pending = this.pendingForceOffline;
      if (!pending) {
        throw new Error('没有待重试的强制下线请求');
      }
      this.forceOfflineSubmitting = true;
      try {
        const result = await forceOfflineUser(
          { userId: pending.userId },
          pending.idempotencyKey,
        );
        this.pendingForceOffline = null;
        return result;
      } catch (error) {
        if (!isBusinessError(error) || error.code !== -1) {
          this.pendingForceOffline = null;
        }
        throw error;
      } finally {
        this.forceOfflineSubmitting = false;
      }
    },
  },
});
