import { defineStore } from 'pinia';

import { clearMemoryToken, setMemoryToken } from '@/api/http';
import type { LoginResponse, LoginUser } from '@/api/auth';

interface AuthState {
  token: string | null;
  expiresAt: string | null;
  passwordChangeRequired: boolean;
  passwordExpired: boolean;
  currentUser: LoginUser | null;
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    token: null,
    expiresAt: null,
    passwordChangeRequired: false,
    passwordExpired: false,
    currentUser: null,
  }),
  getters: {
    isAuthenticated(state): boolean {
      return state.token !== null && state.token.length > 0;
    },
  },
  actions: {
    signIn(response: LoginResponse): void {
      this.token = response.token;
      this.expiresAt = response.expiresAt;
      this.passwordChangeRequired = response.passwordChangeRequired;
      this.passwordExpired = response.passwordExpired;
      this.currentUser = { ...response.user };
      setMemoryToken(response.token);
    },
    signOut(): void {
      this.token = null;
      this.expiresAt = null;
      this.passwordChangeRequired = false;
      this.passwordExpired = false;
      this.currentUser = null;
      clearMemoryToken();
    },
  },
});
