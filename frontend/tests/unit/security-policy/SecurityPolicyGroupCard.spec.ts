import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import SecurityPolicyGroupCard from '@/views/security-policy/SecurityPolicyGroupCard.vue';
import {
  SECURITY_POLICY_DEFAULTS,
  SECURITY_POLICY_FIELD_DEFINITIONS,
  createFormValues,
} from '@/views/security-policy/securityPolicyFormat';

const passwordFields = SECURITY_POLICY_FIELD_DEFINITIONS.filter((field) =>
  ['passwordMinLength', 'passwordMaxLength', 'passwordRequiredCategories', 'passwordExpireDays'].includes(
    field.field,
  ),
);

describe('P08 安全策略分组卡片组件', () => {
  it('渲染分组标题、字段标签、范围与默认值提示及受控输入值', () => {
    const wrapper = mount(SecurityPolicyGroupCard, {
      props: {
        title: '密码策略',
        fields: passwordFields,
        values: createFormValues(SECURITY_POLICY_DEFAULTS),
        errors: {},
      },
    });

    expect(wrapper.find('h2').text()).toBe('密码策略');
    expect(wrapper.find('label[for="passwordMinLength"]').text()).toContain('密码最小长度');
    expect(wrapper.find('#passwordMinLength').attributes('value')).toBe('8');
    expect(wrapper.find('#passwordMinLength-hint').text()).toBe('个字符，范围 6 至 20，默认 8');
    expect(wrapper.find('#passwordMaxLength-hint').text()).toBe('个字符，范围 8 至 32，默认 20');
    expect(wrapper.find('#passwordRequiredCategories-hint').text()).toBe('类，范围 2 至 4，默认 3');
    expect(wrapper.find('#passwordExpireDays-hint').text()).toBe('天，范围 1 至 365，默认 90');
    expect(wrapper.findAll('input')).toHaveLength(4);
  });

  it('输入与失焦发出语义事件，错误时展示 role=alert 并关联 aria 属性', async () => {
    const wrapper = mount(SecurityPolicyGroupCard, {
      props: {
        title: '密码策略',
        fields: passwordFields,
        values: { ...createFormValues(SECURITY_POLICY_DEFAULTS), passwordMinLength: '5' },
        errors: { passwordMinLength: '密码最小长度须在 6 至 20 范围内，请调整后重试。' },
      },
    });

    const input = wrapper.find('#passwordMinLength');
    expect(input.attributes('aria-invalid')).toBe('true');
    expect(input.attributes('aria-describedby')).toBe('passwordMinLength-error');
    expect(input.attributes('aria-errormessage')).toBe('passwordMinLength-error');
    const error = wrapper.find('#passwordMinLength-error');
    expect(error.exists()).toBe(true);
    expect(error.attributes('role')).toBe('alert');
    expect(error.text()).toBe('密码最小长度须在 6 至 20 范围内，请调整后重试。');

    await input.setValue('12');
    await input.trigger('blur');

    expect(wrapper.emitted('update')).toEqual([['passwordMinLength', '12']]);
    expect(wrapper.emitted('blur')).toEqual([['passwordMinLength']]);
  });

  it('只读模式使用 readonly 属性而非 disabled 灰化，提交中可禁用输入', () => {
    const wrapper = mount(SecurityPolicyGroupCard, {
      props: {
        title: '密码策略',
        fields: passwordFields,
        values: createFormValues(SECURITY_POLICY_DEFAULTS),
        errors: {},
        readOnly: true,
      },
    });

    const input = wrapper.find('#passwordMinLength');
    expect(input.attributes('readonly')).toBeDefined();
    expect(input.attributes('disabled')).toBeUndefined();

    const submitting = mount(SecurityPolicyGroupCard, {
      props: {
        title: '密码策略',
        fields: passwordFields,
        values: createFormValues(SECURITY_POLICY_DEFAULTS),
        errors: {},
        disabled: true,
      },
    });
    expect(submitting.find('#passwordMinLength').attributes('disabled')).toBeDefined();
  });
});
