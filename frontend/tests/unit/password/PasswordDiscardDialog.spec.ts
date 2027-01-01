import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import PasswordDiscardDialog from '@/views/password/PasswordDiscardDialog.vue';

describe('P02 放弃未保存修改确认框', () => {
  it('展示标题、正文与继续编辑/放弃修改按钮且默认焦点在继续编辑', () => {
    const wrapper = mount(PasswordDiscardDialog, { attachTo: document.body });

    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.attributes('aria-modal')).toBe('true');
    expect(dialog.text()).toContain('放弃未保存的修改？');
    expect(dialog.text()).toContain('你在此页面有尚未保存的内容，离开后将丢失。');
    expect(wrapper.find('button.secondary-button').text()).toBe('继续编辑');
    expect(wrapper.find('button.danger-button').text()).toBe('放弃修改');
    expect(document.activeElement).toBe(wrapper.find('button.secondary-button').element);

    wrapper.unmount();
  });

  it('点击按钮发出 cancel/confirm 且 Escape 发出 cancel', async () => {
    const wrapper = mount(PasswordDiscardDialog);

    await wrapper.find('button.secondary-button').trigger('click');
    await wrapper.find('button.danger-button').trigger('click');
    await wrapper.find('[role="dialog"]').trigger('keydown', { key: 'Escape' });

    expect(wrapper.emitted('cancel')).toHaveLength(2);
    expect(wrapper.emitted('confirm')).toHaveLength(1);
  });

  it('Tab 在弹窗内循环并支持关闭后焦点恢复', async () => {
    const trigger = document.createElement('button');
    document.body.appendChild(trigger);
    trigger.focus();
    const wrapper = mount(PasswordDiscardDialog, {
      attachTo: document.body,
      props: { returnFocusTo: trigger },
    });

    const continueButton = wrapper.find('button.secondary-button').element as HTMLElement;
    const discardButton = wrapper.find('button.danger-button').element as HTMLElement;
    discardButton.focus();
    await wrapper.find('[role="dialog"]').trigger('keydown', { key: 'Tab' });
    expect(document.activeElement).toBe(continueButton);

    await wrapper.find('[role="dialog"]').trigger('keydown', { key: 'Tab', shiftKey: true });
    expect(document.activeElement).toBe(discardButton);

    wrapper.unmount();
    expect(document.activeElement).toBe(trigger);
    trigger.remove();
  });
});
