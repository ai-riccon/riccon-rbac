import { flushPromises, mount } from '@vue/test-utils';
import { afterEach, describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/menu';
import MenuFormDrawer from '@/views/menu/MenuFormDrawer.vue';
import type { MenuParentOption } from '@/views/menu/menuFormat';

const PARENT_OPTIONS: MenuParentOption[] = [
  {
    menuId: '0', menuName: '根级（无上级）', menuType: 'DIRECTORY', depth: 0,
    label: '根级（无上级）', isRoot: true, disabled: false, disabledReason: '',
  },
  {
    menuId: '1', menuName: '系统管理', menuType: 'DIRECTORY', depth: 0,
    label: '　系统管理', isRoot: false, disabled: false, disabledReason: '',
  },
  {
    menuId: '2', menuName: '菜单管理', menuType: 'MENU', depth: 1,
    label: '　　菜单管理', isRoot: false, disabled: false, disabledReason: '',
  },
  {
    menuId: '3', menuName: '按钮节点', menuType: 'BUTTON', depth: 2,
    label: '　　　按钮节点', isRoot: false, disabled: true, disabledReason: '按钮不可包含子节点',
  },
  {
    menuId: '4', menuName: '自身或下级', menuType: 'DIRECTORY', depth: 1,
    label: '　　自身或下级', isRoot: false, disabled: true, disabledReason: '不可移动到自身或下级节点',
  },
];

function menuNode(overrides: Partial<MenuTreeNode> = {}): MenuTreeNode {
  return {
    menuId: '2',
    parentId: '1',
    menuName: '菜单管理',
    menuType: 'MENU',
    permissionCode: 'sys:menu',
    displayOrder: 1,
    enableStatus: 'ENABLED',
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [],
    ...overrides,
  };
}

function mountDrawer(props: Record<string, unknown> = {}, attachTo?: HTMLElement) {
  return mount(MenuFormDrawer, {
    props: {
      mode: 'create',
      initialParentId: '0',
      parentOptions: PARENT_OPTIONS,
      ...props,
    } as never,
    attachTo,
  });
}

describe('P05 菜单表单抽屉', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('新增模式渲染必填字段、目录权限标识禁用并提交校验错误摘要', async () => {
    const wrapper = mountDrawer({}, document.body);

    expect(wrapper.find('[role="dialog"]').text()).toContain('新增菜单节点');
    for (const [id, label] of [
      ['menuParentId', '上级节点'],
      ['menuType', '节点类型'],
      ['menuName', '名称'],
      ['permissionCode', '权限标识'],
      ['displayOrder', '显示顺序'],
      ['enableStatus', '状态'],
    ]) {
      expect(wrapper.find(`label[for="${id}"]`).text()).toContain(label);
    }
    expect(wrapper.find('#menuParentId').attributes('required')).toBeDefined();
    expect(wrapper.find('#menuName').attributes('aria-required')).toBe('true');
    expect(wrapper.find('#displayOrder').attributes('aria-required')).toBe('true');
    expect((wrapper.find('#menuParentId').element as HTMLSelectElement).value).toBe('0');
    expect((wrapper.find('#menuType').element as HTMLSelectElement).value).toBe('DIRECTORY');
    expect((wrapper.find('#permissionCode').element as HTMLInputElement).disabled).toBe(true);
    expect(wrapper.text()).toContain('目录不设置权限标识，保存时置空。');
    const disabledOptions = wrapper.findAll('#menuParentId option').filter((option) => option.attributes('disabled') !== undefined);
    expect(disabledOptions).toHaveLength(2);
    expect(disabledOptions[0].text()).toContain('按钮不可包含子节点');
    expect(disabledOptions[1].text()).toContain('不可移动到自身或下级节点');

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.find('[role="alert"]').text()).toContain('请修正以下问题后再提交');
    expect(wrapper.text()).toContain('请输入节点名称。');
    expect(wrapper.text()).toContain('显示顺序必须为正整数。');
    expect(wrapper.find('#menuName').attributes('aria-invalid')).toBe('true');
    expect(wrapper.find('#menuName').attributes('aria-describedby')).toContain('menuName-error');
    expect(wrapper.find('#displayOrder').attributes('aria-describedby')).toContain('displayOrder-error');
    expect(document.activeElement).toBe(wrapper.find('.form-error-summary').element);
    expect(wrapper.emitted('submit')).toBeUndefined();
    wrapper.unmount();
  });

  it('切换上级为菜单时联动节点类型为按钮并允许填写权限标识后提交', async () => {
    const wrapper = mountDrawer();
    await wrapper.find('#menuParentId').setValue('2');

    expect((wrapper.find('#menuType').element as HTMLSelectElement).value).toBe('BUTTON');
    expect((wrapper.find('#permissionCode').element as HTMLInputElement).disabled).toBe(false);
    expect(wrapper.findAll('#menuType option').map((option) => option.attributes('value'))).toEqual(['BUTTON']);

    await wrapper.find('#menuName').setValue('新增按钮');
    await wrapper.find('#permissionCode').setValue('sys:menu:create');
    await wrapper.find('#displayOrder').setValue('1');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.emitted('submit')).toHaveLength(1);
    expect(wrapper.emitted('submit')![0][0]).toEqual({
      parentId: '2',
      menuType: 'BUTTON',
      menuName: '新增按钮',
      permissionCode: 'sys:menu:create',
      displayOrder: '1',
      enableStatus: 'ENABLED',
    });
  });

  it('切换类型为目录时清空并禁用权限标识', async () => {
    const wrapper = mountDrawer();
    await wrapper.find('#menuParentId').setValue('1');
    await wrapper.find('#menuType').setValue('MENU');
    await wrapper.find('#permissionCode').setValue('sys:menu:custom');
    expect((wrapper.find('#permissionCode').element as HTMLInputElement).value).toBe('sys:menu:custom');

    await wrapper.find('#menuType').setValue('DIRECTORY');

    expect((wrapper.find('#permissionCode').element as HTMLInputElement).value).toBe('');
    expect((wrapper.find('#permissionCode').element as HTMLInputElement).disabled).toBe(true);
    wrapper.unmount();
  });

  it('编辑模式只读展示类型与状态并预填原字段', async () => {
    const wrapper = mountDrawer({
      mode: 'edit',
      target: menuNode(),
      initialParentId: '1',
    });

    expect(wrapper.find('[role="dialog"]').text()).toContain('编辑菜单节点「菜单管理」');
    expect(wrapper.text()).toContain('节点类型创建后不可修改');
    expect(wrapper.text()).toContain('状态变更请在列表中通过启用或停用操作完成');
    const typeSelect = wrapper.find('#menuType');
    const statusSelect = wrapper.find('#enableStatus');
    expect(typeSelect.attributes('disabled')).toBeDefined();
    expect(statusSelect.attributes('disabled')).toBeDefined();
    expect((typeSelect.element as HTMLSelectElement).value).toBe('MENU');
    expect((statusSelect.element as HTMLSelectElement).value).toBe('ENABLED');
    expect((wrapper.find('#menuName').element as HTMLInputElement).value).toBe('菜单管理');
    expect((wrapper.find('#permissionCode').element as HTMLInputElement).value).toBe('sys:menu');
    expect((wrapper.find('#displayOrder').element as HTMLInputElement).value).toBe('1');
    expect(wrapper.find('button[type="submit"]').text()).toBe('保存修改');

    await wrapper.find('#menuName').setValue('菜单管理改');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.emitted('submit')![0][0]).toEqual({
      parentId: '1',
      menuType: 'MENU',
      menuName: '菜单管理改',
      permissionCode: 'sys:menu',
      displayOrder: '2',
      enableStatus: 'ENABLED',
    });
    wrapper.unmount();
  });

  it('编辑目录时权限标识字段禁用并保持为空', async () => {
    const target = menuNode({
      menuId: '1', parentId: '0', menuName: '系统管理', menuType: 'DIRECTORY', permissionCode: null,
    });
    const wrapper = mountDrawer({
      mode: 'edit',
      target,
      initialParentId: '0',
      parentOptions: PARENT_OPTIONS,
    });

    expect((wrapper.find('#permissionCode').element as HTMLInputElement).disabled).toBe(true);
    expect(wrapper.text()).toContain('目录不设置权限标识，保存时置空。');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');
    expect(wrapper.emitted('submit')![0][0]).toMatchObject({
      menuType: 'DIRECTORY',
      permissionCode: '',
      displayOrder: '2',
    });
    wrapper.unmount();
  });

  it('展示服务端字段错误并支持刷新数据与网络重试入口', async () => {
    const wrapper = mountDrawer({
      mode: 'edit',
      target: menuNode(),
      initialParentId: '1',
      submitError: '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
      fieldErrors: { permissionCode: '权限标识已存在，请更换。' },
      showRefresh: true,
      canRetry: true,
    }, document.body);

    const alert = wrapper.find('[role="alert"]');
    expect(alert.text()).toContain('权限标识已存在，请更换。');
    expect(alert.text()).toContain('数据状态已变化');
    expect(wrapper.find('#permissionCode').attributes('aria-describedby')).toContain('permissionCode-error');

    await wrapper.setProps({ submitError: '服务端返回新的失败原因。' });
    await flushPromises();
    expect(document.activeElement).toBe(wrapper.find('.form-error-summary').element);
    await wrapper.findAll('button').find((button) => button.text() === '刷新数据')!.trigger('click');
    await wrapper.findAll('button').find((button) => button.text() === '重试')!.trigger('click');

    expect(wrapper.emitted('refresh')).toHaveLength(1);
    expect(wrapper.emitted('retry')).toHaveLength(1);
    wrapper.unmount();
  });

  it('未保存修改时取消先弹出放弃确认框且默认焦点在继续编辑，beforeunload 被阻止', async () => {
    const wrapper = mountDrawer({}, document.body);
    await wrapper.find('#menuName').setValue('已修改');

    const beforeUnload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(beforeUnload);
    expect(beforeUnload.defaultPrevented).toBe(true);

    await wrapper.findAll('button').find((button) => button.text() === '取消')!.trigger('click');
    await flushPromises();
    const discardDialog = wrapper.find('[role="dialog"][aria-labelledby="menu-discard-title"]');
    expect(discardDialog.exists()).toBe(true);
    expect(discardDialog.text()).toContain('放弃未保存的修改？');
    expect(discardDialog.text()).toContain('你在此页面有尚未保存的内容，离开后将丢失。');
    expect(document.activeElement?.textContent).toContain('继续编辑');

    await discardDialog.findAll('button').find((button) => button.text() === '继续编辑')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="dialog"][aria-labelledby="menu-discard-title"]').exists()).toBe(false);
    expect(document.activeElement?.textContent).toContain('取消');
    expect(wrapper.emitted('cancel')).toBeUndefined();

    await wrapper.findAll('button').find((button) => button.text() === '取消')!.trigger('click');
    await flushPromises();
    await wrapper
      .find('[aria-labelledby="menu-discard-title"]')
      .findAll('button')
      .find((button) => button.text() === '放弃修改')!
      .trigger('click');
    expect(wrapper.emitted('cancel')).toHaveLength(1);
    wrapper.unmount();
  });

  it('提交中禁用提交与取消且 Esc 不关闭抽屉', async () => {
    const wrapper = mountDrawer({ submitting: true }, document.body);

    const submitButton = wrapper.find('button[type="submit"]');
    expect(submitButton.attributes('disabled')).toBeDefined();
    expect(submitButton.attributes('aria-busy')).toBe('true');
    const cancelButton = wrapper.findAll('button').find((button) => button.text() === '取消')!;
    expect(cancelButton.attributes('disabled')).toBeDefined();
    await wrapper.find('[role="dialog"]').trigger('keydown', { key: 'Escape' });
    await flushPromises();
    expect(wrapper.emitted('cancel')).toBeUndefined();
    expect(wrapper.find('[aria-labelledby="menu-discard-title"]').exists()).toBe(false);
    wrapper.unmount();
  });
});
