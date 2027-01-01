import { mount } from '@vue/test-utils';
import { defineComponent, h, nextTick, ref } from 'vue';
import { describe, expect, it } from 'vitest';

import UserConfirmDialog from '@/views/user/UserConfirmDialog.vue';
import UserFullInfoDialog from '@/views/user/UserFullInfoDialog.vue';
import UserResetPasswordDialog from '@/views/user/UserResetPasswordDialog.vue';

describe('P03 用户确认、重置密码与完整信息弹窗', () => {
  it('确认弹窗展示标题正文、默认焦点取消并触发确认/取消/重试', async () => {
    const wrapper = mount(UserConfirmDialog, {
      props: {
        open: true,
        title: '停用用户「张*」？',
        body: '停用后该用户将无法登录，其全部在线会话立即失效。你可以在之后重新启用该账号。',
        confirmLabel: '停用用户',
        errorMessage: '网络异常，未能完成请求。请检查网络后重试。',
        canRetry: true,
      },
      attachTo: document.body,
    });
    await wrapper.vm.$nextTick();
    expect(wrapper.text()).toContain('停用用户「张*」？');
    expect(document.activeElement?.textContent).toContain('取消');
    await wrapper.findAll('button').find((b) => b.text() === '停用用户')!.trigger('click');
    await wrapper.findAll('button').find((b) => b.text() === '取消')!.trigger('click');
    await wrapper.findAll('button').find((b) => b.text() === '重试上次操作')!.trigger('click');
    expect(wrapper.emitted('confirm')).toHaveLength(1);
    expect(wrapper.emitted('cancel')).toHaveLength(1);
    expect(wrapper.emitted('retry')).toHaveLength(1);
    wrapper.unmount();
  });

  it('重置密码弹窗校验必填与一致后提交，默认焦点取消并展示字段错误', async () => {
    const wrapper = mount(UserResetPasswordDialog, {
      props: { open: true, realName: '张*', fieldError: '密码字符类别数量不足', canRetry: true },
      attachTo: document.body,
    });
    await wrapper.vm.$nextTick();
    expect(wrapper.text()).toContain('重置用户「张*」的密码');
    expect(document.activeElement?.textContent).toContain('取消');
    expect(wrapper.text()).toContain('密码字符类别数量不足');
    await wrapper.findAll('button').find((b) => b.text() === '重置密码')!.trigger('click');
    expect(wrapper.text()).toContain('请输入新密码。');
    await wrapper.find('#resetNewPassword').setValue('Abcd5678');
    await wrapper.find('#resetConfirmPassword').setValue('Abcd5678');
    await wrapper.findAll('button').find((b) => b.text() === '重置密码')!.trigger('click');
    expect(wrapper.emitted('submit')!.at(-1)![0]).toEqual({ newPassword: 'Abcd5678' });
    await wrapper.findAll('button').find((b) => b.text() === '重试提交')!.trigger('click');
    expect(wrapper.emitted('retry')).toHaveLength(1);
    wrapper.unmount();
  });

  it('完整信息弹窗在加载/成功/失败态展示对应文案且失败不展示明文', async () => {
    const loading = mount(UserFullInfoDialog, { props: { open: true, loading: true } });
    expect(loading.text()).toContain('正在获取完整信息…');
    const success = mount(UserFullInfoDialog, {
      props: {
        open: true,
        loading: false,
        data: { userId: '3', loginAccount: 'zhangsan', realName: '张三' },
      },
    });
    expect(success.text()).toContain('zhangsan');
    expect(success.text()).toContain('张三');
    expect(success.text()).toContain('本次查看已记录操作审计');
    const failure = mount(UserFullInfoDialog, {
      props: { open: true, loading: false, errorMessage: '操作审计记录写入失败，未返回完整信息，请稍后重试。', data: null },
    });
    expect(failure.text()).toContain('操作审计记录写入失败，未返回完整信息，请稍后重试。');
    expect(failure.text()).not.toContain('zhangsan');
  });

  it('弹窗支持 Esc 关闭、Tab 焦点圈定与关闭后焦点返回触发元素', async () => {
    const trigger = document.createElement('button');
    trigger.textContent = '触发按钮';
    document.body.appendChild(trigger);
    trigger.focus();
    const open = ref(true);
    const Host = defineComponent({
      setup() {
        return () => h(UserConfirmDialog, {
          open: open.value,
          title: '停用用户「张*」？',
          body: '停用后该用户将无法登录。',
          confirmLabel: '停用用户',
          onCancel: () => {
            open.value = false;
          },
        });
      },
    });
    const wrapper = mount(Host, { attachTo: document.body });
    await nextTick();
    await nextTick();
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(document.activeElement?.textContent).toContain('取消');
    const buttons = dialog.findAll('button');
    const last = buttons[buttons.length - 1].element as HTMLButtonElement;
    const first = buttons[0].element as HTMLButtonElement;
    last.focus();
    await dialog.trigger('keydown', { key: 'Tab' });
    expect(document.activeElement).toBe(first);
    first.focus();
    await dialog.trigger('keydown', { key: 'Tab', shiftKey: true });
    expect(document.activeElement).toBe(last);
    await dialog.trigger('keydown', { key: 'Escape' });
    await nextTick();
    await nextTick();
    expect(open.value).toBe(false);
    expect(document.activeElement).toBe(trigger);
    wrapper.unmount();
    trigger.remove();
  });
});
