import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import type { DeptTreeNode } from '@/api/dept';
import RoleDataScopeSelector from '@/views/role/RoleDataScopeSelector.vue';

function deptTree(): DeptTreeNode[] {
  return [
    {
      deptId: '1',
      parentId: '0',
      deptName: '根部门',
      displayOrder: 1,
      remark: '',
      isRoot: true,
      version: 0,
      createTime: '2027-01-01T10:00:00+08:00',
      children: [
        {
          deptId: '2',
          parentId: '1',
          deptName: '研发部',
          displayOrder: 1,
          remark: '',
          isRoot: false,
          version: 0,
          createTime: '2027-01-01T10:00:00+08:00',
          children: [],
        },
      ],
    },
  ];
}

describe('RoleDataScopeSelector 数据范围选择器', () => {
  it('展示五种范围说明并支持切换自定义部门勾选', async () => {
    const wrapper = mount(RoleDataScopeSelector, {
      props: {
        modelValue: { dataScopeType: 'SELF', customDeptIds: [] },
        deptTree: deptTree(),
        deptAvailable: true,
      },
    });

    expect(wrapper.text()).toContain('全部');
    expect(wrapper.text()).toContain('本部门及子部门');
    expect(wrapper.text()).toContain('本部门');
    expect(wrapper.text()).toContain('仅本人');
    expect(wrapper.text()).toContain('自定义部门');
    expect(wrapper.text()).toContain('仅包含所选部门本身，不含其下级部门');
    expect(wrapper.find('input[data-dept-id="2"]').exists()).toBe(false);

    await wrapper.find('input[type="radio"][value="CUSTOM"]').setValue(true);
    expect(wrapper.find('input[data-dept-id="2"]').exists()).toBe(true);
    await wrapper.find('input[data-dept-id="2"]').setValue(true);
    expect(wrapper.emitted('update:modelValue')?.at(-1)?.[0]).toEqual({
      dataScopeType: 'CUSTOM',
      customDeptIds: ['2'],
    });
  });

  it('部门树不可用时禁用自定义部门并说明原因', async () => {
    const wrapper = mount(RoleDataScopeSelector, {
      props: {
        modelValue: { dataScopeType: 'SELF', customDeptIds: [] },
        deptTree: [],
        deptAvailable: false,
      },
    });

    const customRadio = wrapper.find('input[type="radio"][value="CUSTOM"]');
    expect(customRadio.attributes('disabled')).toBeDefined();
    expect(customRadio.attributes('aria-describedby')).toBe('custom-dept-reason');
    expect(wrapper.text()).toContain('部门树暂不可用，暂不可选择自定义部门');
    const selfRadio = wrapper.find('input[type="radio"][value="SELF"]');
    expect(selfRadio.attributes('disabled')).toBeUndefined();
  });

  it('字段错误通过 aria-describedby 关联到对应控件', async () => {
    const wrapper = mount(RoleDataScopeSelector, {
      props: {
        modelValue: { dataScopeType: 'CUSTOM', customDeptIds: [] },
        deptTree: deptTree(),
        deptAvailable: true,
        error: '自定义数据范围至少选择一个部门，请勾选部门后再保存。',
        errorField: 'customDeptIds',
      },
    });

    expect(wrapper.find('input[id="data-scope-error"]').exists()).toBe(false);
    expect(wrapper.find('#data-scope-error').text()).toBe('自定义数据范围至少选择一个部门，请勾选部门后再保存。');
    expect(wrapper.find('input[data-dept-id="2"]').attributes('aria-describedby')).toBe('data-scope-error');
    expect(wrapper.find('input[type="radio"][value="CUSTOM"]').attributes('aria-describedby')).toBe('data-scope-error');
    await wrapper.setProps({ errorField: 'dataScopeType' });
    expect(wrapper.find('input[type="radio"][value="SELF"]').attributes('aria-describedby')).toBe('data-scope-error');
  });
});
