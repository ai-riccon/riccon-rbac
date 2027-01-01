import { defineStore } from 'pinia';

import { changeOwnPassword, type ChangePasswordResult } from '@/api/password';
import { createIdempotencyKey, isBusinessError } from '@/api/http';

export type PasswordField = 'oldPassword' | 'newPassword' | 'confirmPassword';

export interface PasswordFormValues {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export type PasswordFormErrors = Partial<Record<PasswordField, string>>;

export type PasswordSubmitResult = 'idle' | 'success' | 'replay';

export interface PendingPasswordChange {
  payload: PasswordFormValues;
  idempotencyKey: string;
}

interface PasswordState {
  form: PasswordFormValues;
  submitting: boolean;
  pendingChange: PendingPasswordChange | null;
  lastResult: PasswordSubmitResult;
  errorCode: number | null;
  errorMessage: string;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

function emptyForm(): PasswordFormValues {
  return { oldPassword: '', newPassword: '', confirmPassword: '' };
}

function sameForm(left: PasswordFormValues, right: PasswordFormValues): boolean {
  return (
    left.oldPassword === right.oldPassword &&
    left.newPassword === right.newPassword &&
    left.confirmPassword === right.confirmPassword
  );
}

export const usePasswordStore = defineStore('password', {
  state: (): PasswordState => ({
    form: emptyForm(),
    submitting: false,
    pendingChange: null,
    lastResult: 'idle',
    errorCode: null,
    errorMessage: '',
  }),
  getters: {
    /**
     * 仅在存在网络失败待重试请求且当前表单载荷未变化时为 true，保证同一请求重试复用原幂等键。
     */
    hasPendingRetry(state): boolean {
      return state.pendingChange !== null && sameForm(state.pendingChange.payload, state.form);
    },
  },
  actions: {
    setField(field: PasswordField, value: string): void {
      this.form = { ...this.form, [field]: value };
    },
    clearSensitive(): void {
      this.form = emptyForm();
      this.pendingChange = null;
    },
    async submit(payload: PasswordFormValues): Promise<ChangePasswordResult> {
      this.submitting = true;
      const snapshot: PasswordFormValues = { ...payload };
      this.form = snapshot;
      if (this.pendingChange === null || !sameForm(this.pendingChange.payload, snapshot)) {
        this.pendingChange = {
          payload: snapshot,
          idempotencyKey: createIdempotencyKey(),
        };
      }
      const pending = this.pendingChange;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const result = await changeOwnPassword(snapshot, pending.idempotencyKey);
        this.pendingChange = null;
        this.lastResult = result.replay ? 'replay' : 'success';
        return result;
      } catch (error) {
        this.lastResult = 'idle';
        if (isBusinessError(error)) {
          this.errorCode = error.code;
          this.errorMessage = error.message;
          if (error.code !== -1) {
            this.pendingChange = null;
          }
        } else {
          this.errorCode = -1;
          this.errorMessage = NETWORK_ERROR_MESSAGE;
          this.pendingChange = null;
        }
        throw error;
      } finally {
        this.submitting = false;
      }
    },
  },
});
