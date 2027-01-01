import { flushPromises, mount } from '@vue/test-utils';
import { afterEach, describe, expect, it } from 'vitest';

import type { DeptTreeNode } from '@/api/dept';
import DeptFormDrawer from '@/views/dept/DeptFormDrawer.vue';

const PARENT_OPTIONS = [
  { deptId: '1', deptName: '根部门', depth: 0, label: '根部门' },
  { deptId: '2', deptName: '部门A', depth: 1, label: '　部门A' },
  { deptId: '3', deptName: '部门B', depth: 1, label: '　部门B' },
];

function deptNode(overrides: Partial<DeptTreeNode> = {}): DeptTreeNode {
  return {
    deptId: '2',
    parentId: '1',
    deptName: '部门A',
    displayOrder: 1,
    remark: '原备注',
    isRoot: false,
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [],
    ...overrides,
  };
}

function mountDrawer(props: Record<string, unknown> = {}, attachTo?: HTMLElement) {
  return mount(DeptFormDrawer, {
    props: {
      mode: 'create',
      initialParentId: '1',
      parentOptions: PARENT_OPTIONS,
      ...props,
    } as never,
    attachTo,
  });
}

describe('P06 部门表单抽屉', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('新增模式渲染必填字段、默认上级与提交校验错误摘要', async () => {
    const wrapper = mountDrawer({ initialParentId: '' }, document.body);

    expect(wrapper.find('[role="dialog"]').text()).toContain('新增部门');
    expect(wrapper.find('label[for="deptParentId"]').text()).toContain('上级部门');
    expect(wrapper.find('label[for="deptName"]').text()).toContain('部门名称');
    expect(wrapper.find('label[for="displayOrder"]').text()).toContain('显示顺序');
    expect(wrapper.find('label[for="remark"]').text()).toContain('备注');
    expect(wrapper.find('#deptParentId').attributes('required')).toBeDefined();
    expect(wrapper.find('#deptName').attributes('aria-required')).toBe('true');
    expect(wrapper.find('#displayOrder').attributes('aria-required')).toBe('true');

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.find('[role="alert"]').text()).toContain('请修正以下问题后再提交');
    expect(wrapper.text()).toContain('请选择上级部门。');
    expect(wrapper.text()).toContain('请输入部门名称。');
    expect(wrapper.text()).toContain('显示顺序必须为正整数。');
    expect(wrapper.find('#deptName').attributes('aria-invalid')).toBe('true');
    expect(wrapper.find('#deptName').attributes('aria-describedby')).toContain('deptName-error');
    expect(wrapper.find('#displayOrder').attributes('aria-describedby')).toContain('displayOrder-error');
    expect(document.activeElement).toBe(wrapper.find('.form-error-summary').element);
    expect(wrapper.emitted('submit')).toBeUndefined();
    wrapper.unmount();
  });

  it('填写合法内容后提交发出 camelCase 表单值', async () => {
    const wrapper = mountDrawer({ initialParentId: '1' });

    await wrapper.find('#deptName').setValue('研发部');
    await wrapper.find('#displayOrder').setValue('3');
    await wrapper.find('#remark').setValue('新备注');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.emitted('submit')).toHaveLength(1);
    expect(wrapper.emitted('submit')![0][0]).toEqual({
      parentId: '1',
      deptName: '研发部',
      displayOrder: '3',
      remark: '新备注',
    });
  });

  it('编辑根部门时上级字段禁用并固定为 0，显示不可调整上级说明', async () => {
    const root = deptNode({ deptId: '1', parentId: '0', deptName: '根部门', isRoot: true });
    const wrapper = mountDrawer({
      mode: 'edit',
      target: root,
      initialParentId: '0',
      parentOptions: [{ deptId: '1', deptName: '根部门', depth: 0, label: '根部门' }],
    });

    expect(wrapper.find('[role="dialog"]').text()).toContain('编辑部门「根部门」');
    const select = wrapper.find('#deptParentId');
    expect(select.attributes('disabled')).toBeDefined();
    expect(wrapper.text()).toContain('根部门不可调整上级，上级固定为无。');
    expect(wrapper.find('button[type="submit"]').text()).toBe('保存修改');

    await wrapper.find('form').trigger('submit');
    expect(wrapper.emitted('submit')![0][0]).toMatchObject({ parentId: '0', deptName: '根部门' });
  });

  it('编辑非根部门提示不可移动到自身或下级部门并预填原值', async () => {
    const wrapper = mountDrawer({
      mode: 'edit',
      target: deptNode(),
      initialParentId: '1',
    });

    expect(wrapper.text()).toContain('编辑部门「部门A」');
    expect(wrapper.text()).toContain('不可移动到自身或下级部门');
    expect((wrapper.find('#deptName').element as HTMLInputElement).value).toBe('部门A');
    expect((wrapper.find('#displayOrder').element as HTMLInputElement).value).toBe('1');
    expect((wrapper.find('#remark').element as HTMLTextAreaElement).value).toBe('原备注');
    expect(wrapper.find('#deptParentId').attributes('disabled')).toBeUndefined();
  });

  it('展示服务端字段错误并支持刷新数据与网络重试入口', async () => {
    const wrapper = mountDrawer({
      mode: 'edit',
      target: deptNode(),
      initialParentId: '1',
      submitError: '数据状态已变化，本次操作未生效。请刷新数据后重试。',
      fieldErrors: { deptName: '同级部门名称已存在，请更换。' },
      showRefresh: true,
      canRetry: true,
    }, document.body);

    const alert = wrapper.find('[role="alert"]');
    expect(alert.text()).toContain('同级部门名称已存在，请更换。');
    expect(alert.text()).toContain('数据状态已变化，本次操作未生效。请刷新数据后重试。');
    expect(wrapper.find('#deptName').attributes('aria-describedby')).toContain('deptName-error');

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
    const wrapper = mountDrawer({ initialParentId: '1' }, document.body);
    await wrapper.find('#deptName').setValue('已修改');

    const beforeUnload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(beforeUnload);
    expect(beforeUnload.defaultPrevented).toBe(true);

    await wrapper.findAll('button').find((button) => button.text() === '取消')!.trigger('click');
    await flushPromises();
    const discardDialog = wrapper.find('[role="dialog"][aria-labelledby="dept-discard-title"]');
    expect(discardDialog.exists()).toBe(true);
    expect(discardDialog.text()).toContain('放弃未保存的修改？');
    expect(discardDialog.text()).toContain('你在此页面有尚未保存的内容，离开后将丢失。');
    expect(document.activeElement?.textContent).toContain('继续编辑');

    await discardDialog.findAll('button').find((button) => button.text() === '继续编辑')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="dialog"][aria-labelledby="dept-discard-title"]').exists()).toBe(false);
    expect(document.activeElement?.textContent).toContain('取消');
    expect(wrapper.emitted('cancel')).toBeUndefined();

    await wrapper.findAll('button').find((button) => button.text() === '取消')!.trigger('click');
    await flushPromises();
    await wrapper
      .find('[aria-labelledby="dept-discard-title"]')
      .findAll('button')
      .find((button) => button.text() === '放弃修改')!
      .trigger('click');
    expect(wrapper.emitted('cancel')).toHaveLength(1);
    wrapper.unmount();
  });

  it('提交中禁用提交与取消且 Esc 不关闭抽屉', async () => {
    const wrapper = mountDrawer({ submitting: true, initialParentId: '1' }, document.body);

    const submitButton = wrapper.find('button[type="submit"]');
    expect(submitButton.attributes('disabled')).toBeDefined();
    expect(submitButton.attributes('aria-busy')).toBe('true');
    const cancelButton = wrapper.findAll('button').find((button) => button.text() === '取消')!;
    expect(cancelButton.attributes('disabled')).toBeDefined();
    await wrapper.find('[role="dialog"]').trigger('keydown', { key: 'Escape' });
    await flushPromises();
    expect(wrapper.emitted('cancel')).toBeUndefined();
    expect(wrapper.find('[aria-labelledby="dept-discard-title"]').exists()).toBe(false);
    wrapper.unmount();
  });
});
