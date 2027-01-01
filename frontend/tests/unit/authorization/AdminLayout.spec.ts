import { defineComponent, h } from 'vue';
import { flushPromises, mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { describe, expect, it } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';

import AdminLayout from '@/layout/AdminLayout.vue';
import type { MenuTreeNode } from '@/api/authz';
import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { menuNode } from './testHelpers';

const StubPage = defineComponent({
  name: 'StubPage',
  render() {
    return h('div', { class: 'stub-page' }, '页面');
  },
});

const MENUS: MenuTreeNode[] = [
  menuNode({
    menuId: '10',
    menuName: '用户管理',
    permissionCode: 'sys:user:list',
    displayOrder: 1,
    children: [
      menuNode({
        menuId: '11',
        parentId: '10',
        menuName: '新增用户',
        menuType: 'BUTTON',
        permissionCode: 'sys:user:create',
      }),
    ],
  }),
  menuNode({
    menuId: '30',
    menuName: '认证与会话',
    menuType: 'DIRECTORY',
    permissionCode: null,
    displayOrder: 4,
    children: [
      menuNode({
        menuId: '31',
        parentId: '30',
        menuName: '在线会话',
        permissionCode: 'sys:session:list',
        displayOrder: 1,
      }),
      menuNode({
        menuId: '32',
        parentId: '30',
        menuName: '安全策略',
        permissionCode: 'sys:security-policy:view',
        displayOrder: 2,
      }),
    ],
  }),
  menuNode({
    menuId: '40',
    menuName: '停用菜单',
    permissionCode: 'sys:off:list',
    enableStatus: 'DISABLED',
  }),
];

async function mountLayout(path: string) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authStore = useAuthStore();
  authStore.signIn({
    token: 'token-layout',
    expiresAt: '2027-01-01T18:00:00+08:00',
    passwordChangeRequired: false,
    passwordExpired: false,
    user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
  });
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      {
        path: '/',
        component: AdminLayout,
        children: [
          { path: 'users', name: 'UserManagement', component: StubPage, meta: { requiresAuth: true, title: '用户管理', permissionCode: 'sys:user:list' } },
          { path: 'sessions', name: 'AuthSessionOnline', component: StubPage, meta: { requiresAuth: true, title: '在线会话', permissionCode: 'sys:session:list' } },
          { path: 'forbidden', name: 'Forbidden', component: StubPage, meta: { requiresAuth: true, title: '无权限访问' } },
          { path: 'password', name: 'PasswordChange', component: StubPage, meta: { requiresAuth: true, title: '修改密码' } },
          { path: 'login', name: 'AuthLogin', component: StubPage, meta: { public: true } },
        ],
      },
    ],
  });
  const authzStore = useAuthzStore();
  authzStore.$patch({
    loaded: true,
    permissionCodes: ['sys:user:list', 'sys:session:list', 'sys:security-policy:view'],
    menus: MENUS,
  });
  await router.push(path);
  await router.isReady();
  const wrapper = mount(
    defineComponent({ render: () => h('div', [h(AdminLayout as never)]) }),
    { global: { plugins: [pinia, router] } },
  );
  await flushPromises();
  return { wrapper, router, authStore, authzStore };
}

describe('管理端布局与导航', () => {
  it('按可见菜单树显示生效菜单与目录并隐藏按钮与停用节点', async () => {
    const { wrapper, router } = await mountLayout('/sessions');
    const navText = wrapper.find('nav').text();
    expect(navText).toContain('用户管理');
    expect(navText).toContain('认证与会话');
    expect(navText).toContain('在线会话');
    expect(navText).toContain('安全策略');
    expect(navText).not.toContain('新增用户');
    expect(navText).not.toContain('停用菜单');

    const active = wrapper.find('a[aria-current="page"]');
    expect(active.exists()).toBe(true);
    expect(active.text()).toBe('在线会话');
    expect(wrapper.find('.breadcrumb').text()).toBe('Riccon RBAC / 认证与会话 / 在线会话');
    expect(wrapper.find('.user-name').text()).toBe('张*');
    expect(wrapper.findAll('button').some((button) => button.text() === '修改密码')).toBe(true);
    expect(wrapper.findAll('button').some((button) => button.text() === '退出登录')).toBe(true);

    await wrapper.findAll('button').find((button) => button.text() === '修改密码')!.trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.path).toBe('/password');
    wrapper.unmount();
  });

  it('无可见菜单的 P12 路由全屏显示并隐藏侧栏与顶栏', async () => {
    const { wrapper, authzStore } = await mountLayout('/forbidden');
    expect(wrapper.find('aside.sidebar').exists()).toBe(true);
    authzStore.$patch({ permissionCodes: [], menus: [] });
    await flushPromises();
    expect(wrapper.find('aside.sidebar').exists()).toBe(false);
    expect(wrapper.find('header.header').exists()).toBe(false);
    expect(wrapper.find('.admin-shell--fullscreen').exists()).toBe(true);
    wrapper.unmount();
  });

  it('点击退出登录清理认证与授权状态并跳转登录页', async () => {
    const { wrapper, router, authStore, authzStore } = await mountLayout('/users');
    await wrapper.findAll('button').find((button) => button.text() === '退出登录')!.trigger('click');
    await flushPromises();
    expect(authStore.isAuthenticated).toBe(false);
    expect(authzStore.loaded).toBe(false);
    expect(router.currentRoute.value.path).toBe('/login');
    wrapper.unmount();
  });
});
