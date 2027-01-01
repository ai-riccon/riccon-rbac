<script setup lang="ts">
import { useRouter } from 'vue-router';

import { useAuthStore } from '@/stores/auth';

defineOptions({ name: 'AdminLayout' });

const router = useRouter();
const authStore = useAuthStore();

async function handleSignOut(): Promise<void> {
  authStore.signOut();
  await router.push('/login');
}
</script>

<template>
  <div class="admin-shell">
    <aside class="sidebar" aria-label="主导航">
      <div class="brand">RICCON RBAC</div>
      <nav class="nav">
        <p class="nav-placeholder">暂无可访问菜单</p>
      </nav>
    </aside>
    <div class="workspace">
      <header class="header">
        <span class="breadcrumb">Riccon RBAC / 首页</span>
        <div class="user-area">
          <span class="user-name">{{ authStore.currentUser?.realName ?? '—' }}</span>
          <button type="button" class="sign-out" @click="handleSignOut">退出登录</button>
        </div>
      </header>
      <main class="content">
        <h1 class="page-title">Riccon RBAC 管理端</h1>
        <p class="page-description">登录成功。当前任务仅交付管理端骨架与登录页，业务菜单由后续任务接入。</p>
      </main>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/tokens' as tokens;

.admin-shell {
  display: flex;
  min-height: 100vh;
  background: var(--ric-color-bg-canvas);
}

.sidebar {
  width: var(--ric-layout-sidebar-width);
  padding: var(--ric-space-24) var(--ric-space-16);
  background: var(--ric-color-nav-bg);
  color: var(--ric-color-nav-text);
}

.brand {
  margin-bottom: var(--ric-space-24);
  font-size: var(--ric-font-size-16);
  font-weight: var(--ric-font-weight-semibold);
  letter-spacing: var(--ric-font-letter-spacing-tag);
  color: var(--ric-color-on-primary);
}

.nav-placeholder {
  margin: 0;
  color: var(--ric-color-nav-muted);
  font-size: var(--ric-font-size-14);
}

.workspace {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--ric-space-16);
  min-height: var(--ric-layout-header-height);
  padding: 0 var(--ric-space-24);
  border-bottom: var(--ric-border-width) solid var(--ric-color-border-subtle);
  background: var(--ric-color-bg-surface);
}

.breadcrumb {
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-14);
}

.user-area {
  display: flex;
  align-items: center;
  gap: var(--ric-space-12);
}

.user-name {
  color: var(--ric-color-text-primary);
  font-size: var(--ric-font-size-14);
}

.sign-out {
  min-height: var(--ric-control-height-sm);
  padding: 0 var(--ric-space-12);
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-bg-surface);
  color: var(--ric-color-text-primary);
  cursor: pointer;
}

.content {
  width: 100%;
  max-width: var(--ric-layout-content-max);
  padding: var(--ric-space-24);
}

.page-title {
  margin: 0 0 var(--ric-space-8);
  font-size: var(--ric-font-size-24);
  font-weight: var(--ric-font-weight-semibold);
  line-height: var(--ric-line-height-heading);
}

.page-description {
  margin: 0;
  color: var(--ric-color-text-secondary);
}

@media (max-width: tokens.$ric-breakpoint-tablet - 1px) {
  .admin-shell {
    flex-direction: column;
  }

  .sidebar {
    width: 100%;
    padding: var(--ric-space-12) var(--ric-space-16);
  }

  .brand {
    margin-bottom: var(--ric-space-8);
  }

  .header {
    flex-wrap: wrap;
    padding: var(--ric-space-8) var(--ric-space-12);
  }

  .content {
    padding: var(--ric-space-12);
  }
}
</style>
