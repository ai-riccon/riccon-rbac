import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import PasswordInput from '@/components/password-policy/PasswordInput.vue';

describe('密码输入组件', () => {
  it('默认以 type=password 遮罩输入并提供显示/隐藏切换按钮', async () => {
    const wrapper = mount(PasswordInput, {
      props: {
        id: 'newPassword',
        modelValue: 'Newp5678',
        placeholder: '请输入新密码',
        autocomplete: 'new-password',
        required: true,
      },
    });

    const input = wrapper.find('#newPassword');
    expect(input.attributes('type')).toBe('password');
    expect(input.attributes('placeholder')).toBe('请输入新密码');
    expect(input.attributes('autocomplete')).toBe('new-password');
    expect(input.attributes('required')).toBeDefined();
    expect(input.attributes('aria-required')).toBe('true');
    const toggle = wrapper.find('button.password-input-toggle');
    expect(toggle.text()).toBe('显示密码');
    expect(toggle.attributes('aria-controls')).toBe('newPassword');
    expect(toggle.attributes('aria-pressed')).toBe('false');

    await toggle.trigger('click');
    expect(wrapper.find('#newPassword').attributes('type')).toBe('text');
    expect(toggle.text()).toBe('隐藏密码');
    expect(toggle.attributes('aria-pressed')).toBe('true');
  });

  it('输入与失焦事件向父组件同步且透传 aria-invalid 与 aria-describedby', async () => {
    const wrapper = mount(PasswordInput, {
      props: {
        id: 'oldPassword',
        modelValue: '',
        invalid: true,
        describedBy: 'oldPassword-error',
      },
    });

    const input = wrapper.find('#oldPassword');
    expect(input.attributes('aria-invalid')).toBe('true');
    expect(input.attributes('aria-describedby')).toBe('oldPassword-error');
    await input.setValue('Oldp1234');
    await input.trigger('blur');
    expect(wrapper.emitted('update:modelValue')?.[0]).toEqual(['Oldp1234']);
    expect(wrapper.emitted('blur')).toHaveLength(1);
  });

  it('禁用时输入与切换按钮均禁用', async () => {
    const wrapper = mount(PasswordInput, {
      props: {
        id: 'confirmPassword',
        modelValue: 'Newp5678',
        disabled: true,
      },
    });

    expect(wrapper.find('#confirmPassword').attributes('disabled')).toBeDefined();
    const toggle = wrapper.find('button.password-input-toggle');
    expect(toggle.attributes('disabled')).toBeDefined();
    await toggle.trigger('click');
    expect(wrapper.find('#confirmPassword').attributes('type')).toBe('password');
  });
});
