<script setup lang="ts">
import { computed, getCurrentInstance, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter, type RouteLocationNormalizedLoaded } from 'vue-router';

import { installPermissionDirective } from '@/directives/permission';
import AdminHomeView from '@/layout/AdminHomeView.vue';
import { useMenuStatusAuthorizationRefresh } from '@/layout/menuStatusRefresh';
import SidebarNav from '@/layout/SidebarNav.vue';
import { buildBreadcrumb, buildNavItems, firstVisibleLeafRoute } from '@/layout/navigation';
import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { resolveReturnTarget } from '@/views/forbidden/forbiddenFormat';

defineOptions({ name: 'AdminLayout' });

const FORBIDDEN_ROUTE_NAME = 'Forbidden';
const PASSWORD_CHANGE_PATH = '/password';
const SECURITY_POLICY_UPDATE_PERMISSION = 'sys:security-policy:update';
const SESSION_FORCE_LOGOUT_PERMISSION = 'sys:session:force-logout';
const MENU_WRITE_PERMISSIONS = [
  'sys:menu:create',
  'sys:menu:update',
  'sys:menu:status',
  'sys:menu:delete',
];

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const authzStore = useAuthzStore();
const isMobileNavOpen = ref(false);

useMenuStatusAuthorizationRefresh();

const instance = getCurrentInstance();
if (instance) {
  installPermissionDirective(instance.appContext.app);
}

const navItems = computed(() => buildNavItems(authzStore.menus, authzStore.permissionCodes));
const firstLeafRoute = computed(() => firstVisibleLeafRoute(authzStore.menus, authzStore.permissionCodes));
const isMenuReadOnly = computed(
  () => !MENU_WRITE_PERMISSIONS.some((code) => authzStore.hasPermission(code)),
);
const isForbiddenRoute = computed(() => route.name === FORBIDDEN_ROUTE_NAME);
const isFullScreen = computed(() => isForbiddenRoute.value && navItems.value.length === 0);
const breadcrumb = computed(() => buildBreadcrumb(
  navItems.value,
  route.path,
  typeof route.meta.title === 'string' ? route.meta.title : '首页',
));

watch(
  () => route.fullPath,
  () => {
    isMobileNavOpen.value = false;
  },
);

async function resolveHomeLanding(): Promise<void> {
  if (!authStore.isAuthenticated) {
    return;
  }
  if (!authzStore.loaded || authzStore.errorCode !== null) {
    await authzStore.refresh();
  }
  if (router.currentRoute.value.path !== '/') {
    return;
  }
  if (authzStore.errorCode !== null) {
    await router.replace('/forbidden');
    return;
  }
  const target = firstVisibleLeafRoute(authzStore.menus, authzStore.permissionCodes);
  await router.replace(target ?? '/forbidden');
}

onMounted(() => {
  void resolveHomeLanding();
});

async function handleBack(target?: string): Promise<void> {
  const destination = typeof target === 'string' && target.trim().length > 0
    ? target
    : resolveReturnTarget(authzStore.lastAvailableRoute, firstLeafRoute.value) ?? '/';
  await router.push(destination);
}

async function handleLogout(): Promise<void> {
  authStore.signOut();
  authzStore.reset();
  await router.push('/login');
}

async function goPasswordChange(): Promise<void> {
  await router.push(PASSWORD_CHANGE_PATH);
}

function routeProps(currentRoute: RouteLocationNormalizedLoaded): Record<string, unknown> {
  switch (currentRoute.name) {
    case FORBIDDEN_ROUTE_NAME:
      return {
        loading: authzStore.loading,
        missingPermission: authzStore.missingPermission,
        hasVisibleMenus: navItems.value.length > 0,
        lastAvailableRoute: authzStore.lastAvailableRoute,
        firstVisibleLeafRoute: firstLeafRoute.value,
        onBack: handleBack,
        onLogout: handleLogout,
        onChangePassword: goPasswordChange,
      };
    case 'UserManagement':
    case 'RoleManagement':
      return {
        permissions: authzStore.permissionCodes,
        onBack: handleBack,
        onLogout: handleLogout,
      };
    case 'MenuManagement':
      return { readOnly: isMenuReadOnly.value, onBack: handleBack, onLogout: handleLogout };
    case 'DeptManagement':
      return { onBack: handleBack, onLogout: handleLogout };
    case 'AuthSessionOnline':
      return {
        canForceLogout: authzStore.hasPermission(SESSION_FORCE_LOGOUT_PERMISSION),
        onLogout: handleLogout,
      };
    case 'SecurityPolicyConfig':
      return {
        canUpdate: authzStore.hasPermission(SECURITY_POLICY_UPDATE_PERMISSION),
        onBack: handleBack,
        onLogout: handleLogout,
      };
    default:
      return {};
  }
}
</script>

<template>
  <div class="admin-shell" :class="{ 'admin-shell--fullscreen': isFullScreen }">
    <aside
      v-if="!isFullScreen"
      id="admin-sidebar"
      class="sidebar"
      :class="{ 'sidebar--open': isMobileNavOpen }"
      aria-label="侧边导航"
    >
      <div class="brand">RICCON RBAC</div>
      <SidebarNav
        :items="navItems"
        :current-path="route.path"
        :is-loading="authzStore.loading && !authzStore.loaded"
      />
    </aside>
    <div
      v-if="isMobileNavOpen && !isFullScreen"
      class="sidebar-overlay"
      aria-hidden="true"
      @click="isMobileNavOpen = false"
    ></div>
    <div class="workspace">
      <header v-if="!isFullScreen" class="header">
        <div class="header-start">
          <button
            type="button"
            class="menu-toggle"
            aria-controls="admin-sidebar"
            :aria-expanded="isMobileNavOpen ? 'true' : 'false'"
            @click="isMobileNavOpen = !isMobileNavOpen"
          >
            菜单
          </button>
          <span class="breadcrumb">{{ breadcrumb }}</span>
        </div>
        <div class="user-area">
          <span class="user-name">{{ authStore.currentUser?.realName ?? '—' }}</span>
          <button type="button" class="header-button" @click="goPasswordChange">修改密码</button>
          <button type="button" class="header-button" @click="handleLogout">退出登录</button>
        </div>
      </header>
      <main class="content" :class="{ 'content--fullscreen': isFullScreen }">
        <AdminHomeView v-if="route.name === 'AdminHome'" />
        <RouterView v-else v-slot="{ Component, route: currentRoute }">
          <component :is="Component" v-if="Component" v-bind="routeProps(currentRoute)" />
        </RouterView>
      </main>
    </div>
  </div>
</template>

<style scoped lang="scss" src="./styles/AdminLayout.scss"></style>
