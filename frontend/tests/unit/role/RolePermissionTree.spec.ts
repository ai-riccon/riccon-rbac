import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/menu';
import RolePermissionTree from '@/views/role/RolePermissionTree.vue';

function node(overrides: Partial<MenuTreeNode> & { menuId: string; menuName: string }): MenuTreeNode {
  return {
    parentId: '0',
    menuType: 'MENU',
    permissionCode: 'sys:test',
    displayOrder: 1,
    enableStatus: 'ENABLED',
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [],
    ...overrides,
  };
}

function sampleTree(): MenuTreeNode[] {
  return [
    node({
      menuId: '1',
      menuName: '系统管理',
      menuType: 'DIRECTORY',
      permissionCode: null,
      children: [
        node({
          menuId: '2',
          parentId: '1',
          menuName: '用户管理',
          permissionCode: 'sys:user:list',
          children: [
            node({
              menuId: '3',
              parentId: '2',
              menuName: '新增用户',
              menuType: 'BUTTON',
              permissionCode: 'sys:user:create',
            }),
          ],
        }),
      ],
    }),
    node({
      menuId: '4',
      menuName: '停用菜单',
      permissionCode: 'sys:off:menu',
      enableStatus: 'DISABLED',
      children: [
        node({
          menuId: '5',
          parentId: '4',
          menuName: '停用菜单下按钮',
          menuType: 'BUTTON',
          permissionCode: 'sys:off:btn',
        }),
      ],
    }),
  ];
}

describe('RolePermissionTree 权限项树', () => {
  it('展示目录与停用节点禁用原因、计数与勾选交互', async () => {
    const wrapper = mount(RolePermissionTree, {
      props: { modelValue: ['3'], tree: sampleTree() },
    });

    expect(wrapper.text()).toContain('已选 1 项（可分配 2 项）');
    expect(wrapper.text()).toContain('目录不参与授权');
    expect(wrapper.text()).toContain('已停用，不可分配');
    expect(wrapper.text()).toContain('上级已停用，不可分配');
    const dirCheckbox = wrapper.find('input[data-menu-id="1"]');
    expect(dirCheckbox.attributes('disabled')).toBeDefined();
    const disabledCheckbox = wrapper.find('input[data-menu-id="4"]');
    expect(disabledCheckbox.attributes('disabled')).toBeDefined();
    const inheritedCheckbox = wrapper.find('input[data-menu-id="5"]');
    expect(inheritedCheckbox.attributes('disabled')).toBeDefined();

    await wrapper.find('input[data-menu-id="2"]').setValue(true);
    expect(wrapper.emitted('update:modelValue')?.at(-1)).toEqual([['2', '3']]);
  });

  it('搜索按名称或权限标识过滤并保留祖先路径', async () => {
    const wrapper = mount(RolePermissionTree, {
      props: { modelValue: [], tree: sampleTree() },
    });

    await wrapper.find('[data-testid="permission-search"]').setValue('sys:user:create');

    expect(wrapper.text()).toContain('系统管理');
    expect(wrapper.text()).toContain('用户管理');
    expect(wrapper.text()).toContain('新增用户');
    expect(wrapper.text()).not.toContain('停用菜单');
  });

  it('支持节点展开收起并声明 aria-expanded', async () => {
    const wrapper = mount(RolePermissionTree, {
      props: { modelValue: [], tree: sampleTree() },
    });

    const toggle = wrapper.find('button[aria-label="收起 用户管理"]');
    expect(toggle.attributes('aria-expanded')).toBe('true');
    await toggle.trigger('click');
    expect(wrapper.find('button[aria-label="展开 用户管理"]').attributes('aria-expanded')).toBe('false');
    expect(wrapper.text()).not.toContain('新增用户');
    await wrapper.find('button[aria-label="展开 用户管理"]').trigger('click');
    expect(wrapper.text()).toContain('新增用户');
  });

  it('搜索时隐藏展开按钮，且已分配的失效节点可取消勾选移除', async () => {
    const wrapper = mount(RolePermissionTree, {
      props: { modelValue: ['3', '5'], tree: sampleTree() },
    });

    await wrapper.find('[data-testid="permission-search"]').setValue('新增');
    expect(wrapper.find('button[aria-label="收起 用户管理"]').exists()).toBe(false);
    expect(wrapper.find('button[aria-label="展开 用户管理"]').exists()).toBe(false);
    expect(wrapper.text()).toContain('新增用户');
    await wrapper.find('[data-testid="permission-search"]').setValue('');
    const disabledChecked = wrapper.find('input[data-menu-id="5"]');
    expect(disabledChecked.attributes('disabled')).toBeUndefined();
    expect((disabledChecked.element as HTMLInputElement).checked).toBe(true);
    await disabledChecked.setValue(false);
    expect(wrapper.emitted('update:modelValue')?.at(-1)).toEqual([['3']]);
  });
});
