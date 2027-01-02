import { flushPromises, mount } from '@vue/test-utils';
import { afterEach, describe, expect, it } from 'vitest';

import DictConfirmDialog from '@/views/config/dict/DictConfirmDialog.vue';
import DictDiscardDialog from '@/views/config/dict/DictDiscardDialog.vue';
import DictItemFormDrawer from '@/views/config/dict/DictItemFormDrawer.vue';
import DictTypeFormDrawer from '@/views/config/dict/DictTypeFormDrawer.vue';

const TYPE = {
  dictTypeId: '12',
  dictCode: 'user_status',
  dictName: '用户状态',
  enableStatus: 'ENABLED' as const,
  remark: '备注',
  version: 2,
};

const ITEM = {
  dictItemId: '21',
  dictTypeId: '12',
  itemValue: '1',
  itemLabel: '启用',
  displayOrder: 1,
  enableStatus: 'ENABLED' as const,
  version: 0,
};

describe('P09 字典抽屉与对话框', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('新增字典类型抽屉校验必填字段并提交规范化前的表单值', async () => {
    const wrapper = mount(DictTypeFormDrawer, {
      props: { mode: 'create', target: null },
      attachTo: document.body,
    });
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true);
    expect(wrapper.text()).toContain('新增字典类型');
    expect(wrapper.text()).toContain('字典类型编码 *');
    expect(wrapper.text()).toContain('字典类型名称 *');

    await wrapper.findAll('button').find((b) => b.text() === '创建类型')!.trigger('click');
    expect(wrapper.emitted('submit')).toBeUndefined();
    expect(wrapper.text()).toContain('请输入字典类型编码。');
    expect(wrapper.text()).toContain('请输入字典类型名称。');

    await wrapper.find('#dictTypeCode').setValue('user_status');
    await wrapper.find('#dictTypeName').setValue('用户状态');
    await wrapper.find('#dictTypeRemark').setValue('备注');
    await wrapper.findAll('button').find((b) => b.text() === '创建类型')!.trigger('click');
    expect(wrapper.emitted('submit')?.[0]?.[0]).toEqual({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      remark: '备注',
    });
  });

  it('编辑字典类型抽屉编码与状态只读并展示服务端字段错误与刷新入口', async () => {
    const wrapper = mount(DictTypeFormDrawer, {
      props: {
        mode: 'edit',
        target: TYPE,
        submitError: '保存失败，请重试。',
        fieldErrors: { dictName: '字典类型名称不能超过 128 个字符。' },
        showRefresh: true,
        canRetry: true,
      },
      attachTo: document.body,
    });
    expect(wrapper.text()).toContain('编辑字典类型「用户状态」');
    expect(wrapper.text()).toContain('字典类型编码创建后不可修改');
    expect(wrapper.text()).toContain('状态变更请在列表通过停用或启用操作完成');
    expect((wrapper.find('#dictTypeCode').element as HTMLInputElement).readOnly).toBe(true);
    expect(wrapper.text()).toContain('保存失败，请重试。');
    expect(wrapper.text()).toContain('字典类型名称不能超过 128 个字符。');

    await wrapper.findAll('button').find((b) => b.text() === '刷新数据')!.trigger('click');
    await wrapper.findAll('button').find((b) => b.text() === '重试')!.trigger('click');
    expect(wrapper.emitted('refresh')).toHaveLength(1);
    expect(wrapper.emitted('retry')).toHaveLength(1);

    await wrapper.find('#dictTypeName').setValue('用户状态二');
    await wrapper.findAll('button').find((b) => b.text() === '取消')!.trigger('click');
    expect(wrapper.emitted('request-close')?.[0]?.[0]).toBe(true);
  });

  it('新增字典项抽屉校验字段并展示所属类型', async () => {
    const wrapper = mount(DictItemFormDrawer, {
      props: { mode: 'create', dictType: TYPE, target: null },
      attachTo: document.body,
    });
    expect(wrapper.text()).toContain('新增字典项');
    expect(wrapper.text()).toContain('所属类型：用户状态（user_status）');
    expect(wrapper.text()).toContain('字典项标签 *');
    expect(wrapper.text()).toContain('字典项值 *');
    expect(wrapper.text()).toContain('显示顺序 *');

    await wrapper.find('#dictItemLabel').setValue('');
    await wrapper.find('#dictItemValue').setValue('');
    await wrapper.find('#dictItemDisplayOrder').setValue('0');
    await wrapper.findAll('button').find((b) => b.text() === '创建字典项')!.trigger('click');
    expect(wrapper.emitted('submit')).toBeUndefined();
    expect(wrapper.text()).toContain('请输入字典项标签。');
    expect(wrapper.text()).toContain('请输入字典项值。');
    expect(wrapper.text()).toContain('显示顺序必须为正整数。');

    await wrapper.find('#dictItemLabel').setValue('启用');
    await wrapper.find('#dictItemValue').setValue('1');
    await wrapper.find('#dictItemDisplayOrder').setValue('1');
    await wrapper.findAll('button').find((b) => b.text() === '创建字典项')!.trigger('click');
    expect(wrapper.emitted('submit')?.[0]?.[0]).toEqual({
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: '1',
      enableStatus: 'ENABLED',
    });
  });

  it('编辑字典项抽屉状态只读并提示状态变更位置', async () => {
    const wrapper = mount(DictItemFormDrawer, {
      props: { mode: 'edit', dictType: TYPE, target: ITEM },
      attachTo: document.body,
    });
    expect(wrapper.text()).toContain('编辑字典项「启用」');
    expect(wrapper.text()).toContain('状态变更可在列表通过停用或启用操作完成');
    expect(wrapper.find('#dictItemEnableStatusReadonly').exists()).toBe(true);
    await wrapper.findAll('button').find((b) => b.text() === '保存修改')!.trigger('click');
    expect(wrapper.emitted('submit')?.[0]?.[0]).toEqual({
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: '1',
      enableStatus: 'ENABLED',
    });
  });

  it('确认对话框按操作类型展示标题正文确认文案且默认焦点在取消按钮', async () => {
    const deleteType = mount(DictConfirmDialog, {
      props: { kind: 'deleteType', targetName: '用户状态' },
      attachTo: document.body,
    });
    expect(deleteType.text()).toContain('删除字典类型「用户状态」？');
    expect(deleteType.text()).toContain('删除后该类型将从列表移除，此操作不可撤销；存在字典项时不可删除。');
    expect(deleteType.findAll('button').some((b) => b.text() === '删除字典类型')).toBe(true);
    expect(document.activeElement?.textContent).toContain('取消');
    await deleteType.findAll('button').find((b) => b.text() === '取消')!.trigger('click');
    expect(deleteType.emitted('cancel')).toHaveLength(1);

    const disableItem = mount(DictConfirmDialog, {
      props: { kind: 'disableItem', targetName: '启用' },
      attachTo: document.body,
    });
    expect(disableItem.text()).toContain('停用字典项「启用」？');
    expect(disableItem.text()).toContain('停用后按编码读取将不再返回该类型或该项（类型停用时返回空列表）；可稍后重新启用。');
    await disableItem.findAll('button').find((b) => b.text() === '停用')!.trigger('click');
    expect(disableItem.emitted('confirm')).toHaveLength(1);

    const deleteItem = mount(DictConfirmDialog, {
      props: { kind: 'deleteItem', targetName: '启用' },
      attachTo: document.body,
    });
    expect(deleteItem.text()).toContain('删除字典项「启用」？');
    expect(deleteItem.text()).toContain('删除后按该字典项值读取时将不再返回此项，此操作不可撤销。');
    expect(deleteItem.findAll('button').some((b) => b.text() === '删除字典项')).toBe(true);

    const disableType = mount(DictConfirmDialog, {
      props: { kind: 'disableType', targetName: '用户状态' },
      attachTo: document.body,
    });
    expect(disableType.text()).toContain('停用字典类型「用户状态」？');
    await flushPromises();
  });

  it('放弃修改对话框默认聚焦继续编辑并支持 Esc 取消与放弃修改', async () => {
    const wrapper = mount(DictDiscardDialog, {
      props: {},
      attachTo: document.body,
    });
    expect(wrapper.text()).toContain('放弃未保存的修改？');
    expect(wrapper.text()).toContain('你在此页面有尚未保存的内容，离开后将丢失。');
    expect(document.activeElement?.textContent).toContain('继续编辑');
    await wrapper.trigger('keydown', { key: 'Escape' });
    expect(wrapper.emitted('cancel')).toHaveLength(1);
    await wrapper.findAll('button').find((b) => b.text() === '放弃修改')!.trigger('click');
    expect(wrapper.emitted('discard')).toHaveLength(1);
  });
});
