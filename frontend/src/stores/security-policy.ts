import { defineStore } from 'pinia';

import {
  getSecurityPolicy,
  updateSecurityPolicy,
  type SecurityPolicy,
  type UpdateSecurityPolicyRequest,
} from '@/api/security-policy';
import { createIdempotencyKey, isBusinessError } from '@/api/http';
import {
  SECURITY_POLICY_FIELDS,
  createFormValues,
  toUpdateRequest,
  type SecurityPolicyValues,
} from '@/views/security-policy/securityPolicyFormat';

export interface PendingSecurityPolicySave {
  idempotencyKey: string;
  payload: UpdateSecurityPolicyRequest;
}

interface SecurityPolicyState {
  policy: SecurityPolicy | null;
  formValues: SecurityPolicyValues | null;
  initializing: boolean;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  submitting: boolean;
  pendingSave: PendingSecurityPolicySave | null;
  lastReplay: boolean;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

function isSamePayload(
  left: UpdateSecurityPolicyRequest,
  right: UpdateSecurityPolicyRequest,
): boolean {
  return (
    left.passwordMinLength === right.passwordMinLength
    && left.passwordMaxLength === right.passwordMaxLength
    && left.passwordRequiredCategories === right.passwordRequiredCategories
    && left.passwordExpireDays === right.passwordExpireDays
    && left.sessionIdleMinutes === right.sessionIdleMinutes
    && left.sessionAbsoluteHours === right.sessionAbsoluteHours
    && left.captchaExpireMinutes === right.captchaExpireMinutes
    && left.loginFailThreshold === right.loginFailThreshold
    && left.loginLockMinutes === right.loginLockMinutes
    && left.version === right.version
  );
}

export const useSecurityPolicyStore = defineStore('security-policy', {
  state: (): SecurityPolicyState => ({
    policy: null,
    formValues: null,
    initializing: true,
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    submitting: false,
    pendingSave: null,
    lastReplay: false,
  }),
  getters: {
    isForbidden(state): boolean {
      return state.errorCode === 100003;
    },
    version(state): number {
      return state.policy?.version ?? 0;
    },
    isDirty(state): boolean {
      if (!state.policy || !state.formValues) {
        return false;
      }
      const baseline = createFormValues(state.policy);
      return SECURITY_POLICY_FIELDS.some(
        (field) => state.formValues?.[field] !== baseline[field],
      );
    },
  },
  actions: {
    async loadPolicy(): Promise<void> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.initializing = false;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const policy = await getSecurityPolicy();
        if (requestId !== this.requestSeq) {
          return;
        }
        this.policy = policy;
        this.formValues = createFormValues(policy);
        this.pendingSave = null;
        this.lastReplay = false;
      } catch (error) {
        if (requestId !== this.requestSeq) {
          return;
        }
        this.recordError(error);
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
        }
      }
    },
    async refreshPolicy(): Promise<void> {
      await this.loadPolicy();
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
    updateField(field: keyof SecurityPolicyValues, value: string): void {
      if (!this.formValues) {
        return;
      }
      if (this.formValues[field] === value) {
        return;
      }
      if (this.pendingSave) {
        this.pendingSave = null;
      }
      this.formValues = { ...this.formValues, [field]: value };
    },
    async save(): Promise<{ data: SecurityPolicy; replay: boolean }> {
      if (!this.formValues || !this.policy) {
        throw new Error('安全策略尚未加载');
      }
      const payload = toUpdateRequest(this.formValues, this.policy.version);
      if (this.pendingSave && isSamePayload(this.pendingSave.payload, payload)) {
        return this.retrySave();
      }
      const pending: PendingSecurityPolicySave = {
        idempotencyKey: createIdempotencyKey(),
        payload,
      };
      this.pendingSave = pending;
      this.submitting = true;
      this.lastReplay = false;
      try {
        const result = await updateSecurityPolicy(payload, pending.idempotencyKey);
        this.policy = result.data;
        this.formValues = createFormValues(result.data);
        this.pendingSave = null;
        this.lastReplay = result.replay;
        return result;
      } catch (error) {
        if (!isBusinessError(error) || error.code !== -1) {
          this.pendingSave = null;
        }
        throw error;
      } finally {
        this.submitting = false;
      }
    },
    async retrySave(): Promise<{ data: SecurityPolicy; replay: boolean }> {
      const pending = this.pendingSave;
      if (!pending) {
        throw new Error('没有待重试的安全策略保存请求');
      }
      this.submitting = true;
      this.lastReplay = false;
      try {
        const result = await updateSecurityPolicy(pending.payload, pending.idempotencyKey);
        this.policy = result.data;
        this.formValues = createFormValues(result.data);
        this.pendingSave = null;
        this.lastReplay = result.replay;
        return result;
      } catch (error) {
        if (!isBusinessError(error) || error.code !== -1) {
          this.pendingSave = null;
        }
        throw error;
      } finally {
        this.submitting = false;
      }
    },
  },
});
