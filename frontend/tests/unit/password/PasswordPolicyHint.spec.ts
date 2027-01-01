import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import PasswordPolicyHint from '@/components/password-policy/PasswordPolicyHint.vue';

describe('密码策略提示组件', () => {
  it('展示需求说明与长度/类别实时状态且不以密码原文作为提示内容', () => {
    const wrapper = mount(PasswordPolicyHint, {
      props: { password: 'Abcd1234' },
    });

    expect(wrapper.text()).toContain(
      '请设置符合当前安全策略的新密码；长度与字符类别要求以保存时的校验结果为准。',
    );
    expect(wrapper.find('[aria-live="polite"]').exists()).toBe(true);
    const items = wrapper.findAll('li');
    expect(items).toHaveLength(3);
    expect(items.every((item) => item.attributes('data-met') === 'true')).toBe(true);
    expect(wrapper.text()).toContain('不少于 8 个字符');
    expect(wrapper.text()).toContain('不超过 20 个字符');
    expect(wrapper.text()).toContain('包含至少 3 类字符');
    expect(wrapper.text()).toContain('已满足');
    expect(wrapper.html()).not.toContain('Abcd1234');
  });

  it('长度不足时对应条目为未满足而其余条目为已满足', () => {
    const wrapper = mount(PasswordPolicyHint, {
      props: { password: 'Abc123' },
    });

    const items = wrapper.findAll('li');
    expect(items[0].attributes('data-met')).toBe('false');
    expect(items[1].attributes('data-met')).toBe('true');
    expect(items[2].attributes('data-met')).toBe('true');
    expect(wrapper.text()).toContain('未满足');
  });

  it('支持传入自定义策略与空密码初始未满足', () => {
    const wrapper = mount(PasswordPolicyHint, {
      props: {
        password: '',
        policy: { minLength: 10, maxLength: 24, requiredCategories: 4 },
      },
    });

    expect(wrapper.text()).toContain('不少于 10 个字符');
    expect(wrapper.text()).toContain('不超过 24 个字符');
    expect(wrapper.text()).toContain('包含至少 4 类字符');
    expect(
      wrapper.findAll('li').every((item) => item.attributes('data-met') === 'false'),
    ).toBe(true);
  });
});
