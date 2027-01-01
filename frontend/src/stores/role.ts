import { defineStore } from 'pinia';

import {
  assignRoleMenus,
  createRole,
  deleteRole,
  getRoleDetail,
  getRoles,
  updateRole,
  updateRoleDataScope,
  updateRoleStatus,
  type AssignRoleMenusRequest,
  type CreateRoleRequest,
  type DataScopeType,
  type RoleDetail,
  type RoleEnableStatus,
  type RoleIdVersion,
  type RoleItem,
  type RoleStatusResult,
  type RoleWriteResult,
  type UpdateRoleDataScopeRequest,
  type UpdateRoleRequest,
  type UpdateRoleStatusRequest,
} from '@/api/role';
import { createIdempotencyKey, isBusinessError } from '@/api/http';

export interface RoleFilters {
  roleName: string;
  roleCode: string;
  enableStatus: RoleEnableStatus | 'ALL';
}

export type PendingRoleWrite =
  | { type: 'create'; idempotencyKey: string; input: CreateRoleRequest }
  | { type: 'update'; idempotencyKey: string; roleId: string; input: UpdateRoleRequest }
  | { type: 'assignMenus'; idempotencyKey: string; roleId: string; input: AssignRoleMenusRequest }
  | { type: 'dataScope'; idempotencyKey: string; roleId: string; input: UpdateRoleDataScopeRequest }
  | { type: 'status'; idempotencyKey: string; roleId: string; input: UpdateRoleStatusRequest }
  | { type: 'delete'; idempotencyKey: string; roleId: string; version: number };

export interface RetryRoleWriteResult {
  type: PendingRoleWrite['type'];
  result: RoleWriteResult<RoleIdVersion | RoleStatusResult | RoleDataScopeResultLike | null>;
}

interface RoleDataScopeResultLike {
  roleId: string;
  dataScopeType: DataScopeType;
  customDeptIds: string[];
  version: number;
}

interface RoleState {
  list: RoleItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  filters: RoleFilters;
  initializing: boolean;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  detail: RoleDetail | null;
  detailLoading: boolean;
  detailRequestSeq: number;
  detailErrorCode: number | null;
  submitting: boolean;
  pendingWrite: PendingRoleWrite | null;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const useRoleStore = defineStore('role', {
  state: (): RoleState => ({
    list: [],
    total: 0,
    pageNum: 1,
    pageSize: 20,
    filters: { roleName: '', roleCode: '', enableStatus: 'ALL' },
    initializing: true,
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    detail: null,
    detailLoading: false,
    detailRequestSeq: 0,
    detailErrorCode: null,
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
    setFilters(next: Partial<RoleFilters>): void {
      this.filters = { ...this.filters, ...next };
    },
    clearFilters(): void {
      this.filters = { roleName: '', roleCode: '', enableStatus: 'ALL' };
    },
    setPageNum(pageNum: number): void {
      this.pageNum = Math.max(1, pageNum);
    },
    setPageSize(pageSize: number): void {
      this.pageSize = pageSize;
      this.pageNum = 1;
    },
    async loadRoles(): Promise<void> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const result = await getRoles({
          roleName: this.filters.roleName.trim() || undefined,
          roleCode: this.filters.roleCode.trim() || undefined,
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
        this.recordError(error);
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
          this.initializing = false;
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
      this.errorMessage = error instanceof Error ? error.message : NETWORK_ERROR_MESSAGE;
    },
    async loadRoleDetail(roleId: string): Promise<RoleDetail> {
      const requestId = this.detailRequestSeq + 1;
      this.detailRequestSeq = requestId;
      this.detailLoading = true;
      this.detailErrorCode = null;
      try {
        const detail = await getRoleDetail(roleId);
        if (requestId === this.detailRequestSeq) {
          this.detail = detail;
        }
        return detail;
      } catch (error) {
        if (requestId === this.detailRequestSeq) {
          this.detail = null;
          this.detailErrorCode = isBusinessError(error) ? error.code : -1;
        }
        throw error;
      } finally {
        if (requestId === this.detailRequestSeq) {
          this.detailLoading = false;
        }
      }
    },
    resetDetail(): void {
      this.detail = null;
      this.detailErrorCode = null;
    },
    async createRole(input: CreateRoleRequest): Promise<RoleWriteResult<RoleIdVersion>> {
      this.pendingWrite = { type: 'create', idempotencyKey: createIdempotencyKey(), input };
      return (await this.submitPendingWrite()) as RoleWriteResult<RoleIdVersion>;
    },
    async updateRole(roleId: string, input: UpdateRoleRequest): Promise<RoleWriteResult<RoleIdVersion>> {
      this.pendingWrite = { type: 'update', idempotencyKey: createIdempotencyKey(), roleId, input };
      return (await this.submitPendingWrite()) as RoleWriteResult<RoleIdVersion>;
    },
    async assignRoleMenus(
      roleId: string,
      input: AssignRoleMenusRequest,
    ): Promise<RoleWriteResult<RoleIdVersion>> {
      this.pendingWrite = { type: 'assignMenus', idempotencyKey: createIdempotencyKey(), roleId, input };
      return (await this.submitPendingWrite()) as RoleWriteResult<RoleIdVersion>;
    },
    async updateRoleDataScope(
      roleId: string,
      input: UpdateRoleDataScopeRequest,
    ): Promise<RoleWriteResult<RoleDataScopeResultLike>> {
      this.pendingWrite = { type: 'dataScope', idempotencyKey: createIdempotencyKey(), roleId, input };
      return (await this.submitPendingWrite()) as RoleWriteResult<RoleDataScopeResultLike>;
    },
    async updateRoleStatus(
      roleId: string,
      input: UpdateRoleStatusRequest,
    ): Promise<RoleWriteResult<RoleStatusResult>> {
      this.pendingWrite = { type: 'status', idempotencyKey: createIdempotencyKey(), roleId, input };
      return (await this.submitPendingWrite()) as RoleWriteResult<RoleStatusResult>;
    },
    async deleteRole(roleId: string, version: number): Promise<RoleWriteResult<null>> {
      this.pendingWrite = { type: 'delete', idempotencyKey: createIdempotencyKey(), roleId, version };
      return (await this.submitPendingWrite()) as RoleWriteResult<null>;
    },
    async retryPendingWrite(): Promise<RetryRoleWriteResult> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的角色写操作');
      }
      const result = await this.submitPendingWrite();
      return { type: pending.type, result };
    },
    async submitPendingWrite(): Promise<RoleWriteResult<RoleIdVersion | RoleStatusResult | RoleDataScopeResultLike | null>> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的角色写操作');
      }
      this.submitting = true;
      try {
        let result: RoleWriteResult<RoleIdVersion | RoleStatusResult | RoleDataScopeResultLike | null>;
        if (pending.type === 'create') {
          result = await createRole(pending.input, pending.idempotencyKey);
        } else if (pending.type === 'update') {
          result = await updateRole(pending.roleId, pending.input, pending.idempotencyKey);
          this.patchDetailVersion((result.data as RoleIdVersion).version);
        } else if (pending.type === 'assignMenus') {
          result = await assignRoleMenus(pending.roleId, pending.input, pending.idempotencyKey);
          this.patchDetailVersion((result.data as RoleIdVersion).version);
        } else if (pending.type === 'dataScope') {
          result = await updateRoleDataScope(pending.roleId, pending.input, pending.idempotencyKey);
          const data = result.data as RoleDataScopeResultLike;
          if (this.detail && this.detail.roleId === pending.roleId) {
            this.detail = {
              ...this.detail,
              dataScopeType: data.dataScopeType,
              customDeptIds: data.customDeptIds,
              version: data.version,
            };
          }
        } else if (pending.type === 'status') {
          result = await updateRoleStatus(pending.roleId, pending.input, pending.idempotencyKey);
          const data = result.data as RoleStatusResult;
          if (this.detail && this.detail.roleId === pending.roleId) {
            this.detail = {
              ...this.detail,
              enableStatus: data.enableStatus,
              version: data.version,
            };
          }
        } else {
          result = await deleteRole(pending.roleId, pending.version, pending.idempotencyKey);
        }
        this.pendingWrite = null;
        return result;
      } catch (error) {
        if (!isNetworkFailure(error)) {
          this.pendingWrite = null;
        }
        throw error;
      } finally {
        this.submitting = false;
      }
    },
    patchDetailVersion(version: number): void {
      if (this.detail) {
        this.detail = { ...this.detail, version };
      }
    },
  },
});

function isNetworkFailure(error: unknown): boolean {
  return isBusinessError(error) && error.code === -1;
}
