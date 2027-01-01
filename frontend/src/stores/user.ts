import { defineStore } from 'pinia';

import { createIdempotencyKey, isBusinessError } from '@/api/http';
import {
  createUser,
  deleteUser,
  getUsers,
  resetUserPassword,
  updateUser,
  updateUserStatus,
  type CreateUserRequest,
  type ResetUserPasswordRequest,
  type UpdateUserRequest,
  type UpdateUserStatusRequest,
  type UserEnableStatus,
  type UserIdVersion,
  type UserItem,
  type UserStatusResult,
  type UserWriteResult,
} from '@/api/user';

export interface UserFilters {
  loginAccount: string;
  realName: string;
  deptId: string;
  enableStatus: UserEnableStatus | 'ALL';
}

export type PendingUserWrite =
  | { type: 'create'; idempotencyKey: string; input: CreateUserRequest }
  | { type: 'update'; idempotencyKey: string; userId: string; input: UpdateUserRequest }
  | { type: 'status'; idempotencyKey: string; userId: string; input: UpdateUserStatusRequest }
  | { type: 'reset'; idempotencyKey: string; userId: string; input: ResetUserPasswordRequest }
  | { type: 'delete'; idempotencyKey: string; userId: string; version: number };

export interface RetryUserWriteResult {
  type: PendingUserWrite['type'];
  result: UserWriteResult<UserIdVersion | UserStatusResult | null>;
}

interface UserState {
  list: UserItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  filters: UserFilters;
  initializing: boolean;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  submitting: boolean;
  pendingWrite: PendingUserWrite | null;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    list: [],
    total: 0,
    pageNum: 1,
    pageSize: 20,
    filters: { loginAccount: '', realName: '', deptId: '', enableStatus: 'ALL' },
    initializing: true,
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    submitting: false,
    pendingWrite: null,
  }),
  getters: {
    isForbidden(state): boolean {
      return state.errorCode === 100003;
    },
    hasPendingWriteRetry(state): boolean {
      return state.pendingWrite !== null;
    },
  },
  actions: {
    setFilters(next: Partial<UserFilters>): void {
      this.filters = { ...this.filters, ...next };
    },
    clearFilters(): void {
      this.filters = { loginAccount: '', realName: '', deptId: '', enableStatus: 'ALL' };
    },
    setPageNum(pageNum: number): void {
      this.pageNum = Math.max(1, pageNum);
    },
    setPageSize(pageSize: number): void {
      this.pageSize = pageSize;
      this.pageNum = 1;
    },
    async loadUsers(): Promise<void> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const result = await getUsers({
          loginAccount: this.filters.loginAccount.trim() || undefined,
          realName: this.filters.realName.trim() || undefined,
          deptId: this.filters.deptId || undefined,
          enableStatus: this.filters.enableStatus === 'ALL' ? undefined : this.filters.enableStatus,
          pageNum: this.pageNum,
          pageSize: this.pageSize,
        });
        if (requestId !== this.requestSeq) {
          return;
        }
        this.list = result.list;
        this.total = result.total;
      } catch (error) {
        if (requestId !== this.requestSeq) {
          return;
        }
        this.list = [];
        this.total = 0;
        if (isBusinessError(error)) {
          this.errorCode = error.code;
          this.errorMessage = error.message;
        } else {
          this.errorCode = -1;
          this.errorMessage = error instanceof Error ? error.message : NETWORK_ERROR_MESSAGE;
        }
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
          this.initializing = false;
        }
      }
    },
    async createUser(input: CreateUserRequest): Promise<UserWriteResult<UserIdVersion>> {
      this.pendingWrite = { type: 'create', idempotencyKey: createIdempotencyKey(), input };
      return (await this.submitPendingWrite()) as UserWriteResult<UserIdVersion>;
    },
    async updateUser(userId: string, input: UpdateUserRequest): Promise<UserWriteResult<UserIdVersion>> {
      this.pendingWrite = { type: 'update', idempotencyKey: createIdempotencyKey(), userId, input };
      return (await this.submitPendingWrite()) as UserWriteResult<UserIdVersion>;
    },
    async updateUserStatus(userId: string, input: UpdateUserStatusRequest): Promise<UserWriteResult<UserStatusResult>> {
      this.pendingWrite = { type: 'status', idempotencyKey: createIdempotencyKey(), userId, input };
      return (await this.submitPendingWrite()) as UserWriteResult<UserStatusResult>;
    },
    async resetUserPassword(
      userId: string,
      input: ResetUserPasswordRequest,
    ): Promise<UserWriteResult<UserIdVersion>> {
      this.pendingWrite = { type: 'reset', idempotencyKey: createIdempotencyKey(), userId, input };
      return (await this.submitPendingWrite()) as UserWriteResult<UserIdVersion>;
    },
    async deleteUser(userId: string, version: number): Promise<UserWriteResult<null>> {
      this.pendingWrite = { type: 'delete', idempotencyKey: createIdempotencyKey(), userId, version };
      return (await this.submitPendingWrite()) as UserWriteResult<null>;
    },
    async retryPendingWrite(): Promise<RetryUserWriteResult> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的用户写操作');
      }
      const result = await this.submitPendingWrite();
      return { type: pending.type, result };
    },
    async submitPendingWrite(): Promise<UserWriteResult<UserIdVersion | UserStatusResult | null>> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的用户写操作');
      }
      this.submitting = true;
      try {
        let result: UserWriteResult<UserIdVersion | UserStatusResult | null>;
        if (pending.type === 'create') {
          result = await createUser(pending.input, pending.idempotencyKey);
        } else if (pending.type === 'update') {
          result = await updateUser(pending.userId, pending.input, pending.idempotencyKey);
          const data = result.data as UserIdVersion;
          this.patchRow(pending.userId, {
            version: data.version,
            realName: pending.input.realName,
            deptId: pending.input.deptId,
            enableStatus: pending.input.enableStatus,
          });
        } else if (pending.type === 'status') {
          result = await updateUserStatus(pending.userId, pending.input, pending.idempotencyKey);
          const data = result.data as UserStatusResult;
          this.patchRow(pending.userId, { enableStatus: data.enableStatus, version: data.version });
        } else if (pending.type === 'reset') {
          result = await resetUserPassword(pending.userId, pending.input, pending.idempotencyKey);
          const data = result.data as UserIdVersion;
          this.patchRow(pending.userId, { version: data.version });
        } else {
          result = await deleteUser(pending.userId, pending.version, pending.idempotencyKey);
          this.removeRow(pending.userId);
        }
        this.pendingWrite = null;
        return result;
      } catch (error) {
        if (!(isBusinessError(error) && error.code === -1)) {
          this.pendingWrite = null;
        }
        throw error;
      } finally {
        this.submitting = false;
      }
    },
    patchRow(userId: string, patch: Partial<UserItem>): void {
      const index = this.list.findIndex((item) => item.userId === userId);
      if (index >= 0) {
        this.list[index] = { ...this.list[index], ...patch };
      }
    },
    removeRow(userId: string): void {
      const before = this.list.length;
      this.list = this.list.filter((item) => item.userId !== userId);
      if (this.list.length !== before) {
        this.total = Math.max(0, this.total - 1);
      }
    },
  },
});
