import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { clearMemoryToken, getMemoryToken } from '@/api/http';
import { useAuthStore } from '@/stores/auth';

describe('认证状态与内存令牌', () => {
  afterEach(() => {
    clearMemoryToken();
    localStorage.clear();
    sessionStorage.clear();
  });

  it('登录成功时令牌仅保存在内存状态与内存模块', () => {
    setActivePinia(createPinia());
    const store = useAuthStore();

    store.signIn({
      token: 'opaque-token-value',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: false,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
    });

    expect(store.isAuthenticated).toBe(true);
    expect(store.token).toBe('opaque-token-value');
    expect(getMemoryToken()).toBe('opaque-token-value');
    expect(store.currentUser?.loginAccount).toBe('z***n');
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
    expect(document.cookie).toBe('');
  });

  it('退出登录清空内存令牌与用户信息且不触碰持久存储', () => {
    setActivePinia(createPinia());
    const store = useAuthStore();
    store.signIn({
      token: 'opaque-token-value',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: true,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
    });

    store.signOut();

    expect(store.isAuthenticated).toBe(false);
    expect(store.token).toBeNull();
    expect(store.currentUser).toBeNull();
    expect(getMemoryToken()).toBeNull();
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });
});
