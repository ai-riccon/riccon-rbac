import { mount, type VueWrapper } from '@vue/test-utils';
import { afterEach, describe, expect, it } from 'vitest';

import SecurityPolicyDiscardDialog from '@/views/security-policy/SecurityPolicyDiscardDialog.vue';

describe('P08 未保存离开确认框', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('展示标题、正文与按钮，默认焦点在继续编辑，点击放弃修改发出 confirm', async () => {
    const wrapper = await mountDialog();

    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.text()).toContain('放弃未保存的修改？');
    expect(dialog.text()).toContain('安全策略有尚未保存的修改，离开后修改将丢失。');
    expect(dialog.findAll('button').map((button) => button.text())).toEqual(['继续编辑', '放弃修改']);
    expect(document.activeElement?.textContent).toContain('继续编辑');

    const confirmButton = dialog.findAll('button').find((button) => button.text() === '放弃修改');
    await confirmButton!.trigger('click');

    expect(wrapper.emitted('confirm')).toHaveLength(1);
    wrapper.unmount();
  });

  it('Escape 键取消离开，继续编辑与取消均发出 cancel', async () => {
    const wrapper = await mountDialog();
    const dialog = wrapper.find('[role="dialog"]');

    await dialog.trigger('keydown', { key: 'Escape' });
    expect(wrapper.emitted('cancel')).toHaveLength(1);

    const continueButton = dialog.findAll('button').find((button) => button.text() === '继续编辑');
    await continueButton!.trigger('click');
    expect(wrapper.emitted('cancel')).toHaveLength(2);
    wrapper.unmount();
  });
});

async function mountDialog(): Promise<VueWrapper> {
  const wrapper = mount(SecurityPolicyDiscardDialog, {
    props: { returnFocusTo: null },
    attachTo: document.body,
  });
  await wrapper.vm.$nextTick();
  return wrapper;
}
