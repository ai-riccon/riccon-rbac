import { mount } from '@vue/test-utils';
import { afterEach, describe, expect, it } from 'vitest';

import ForbiddenPage from '@/views/forbidden/ForbiddenPage.vue';

function mountPage(props: Record<string, unknown> = {}) {
  return mount(ForbiddenPage, { props, attachTo: document.body });
}

function buttonByText(root: ReturnType<typeof mountPage>, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  return button!;
}

describe('P12 无权限 403 页面', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('路由守卫首次解析时展示启动态文案且不提供操作按钮', () => {
    const wrapper = mountPage({ loading: true });

    expect(wrapper.text()).toContain('正在校验访问权限…');
    expect(wrapper.findAll('button')).toHaveLength(0);
    expect(wrapper.find('[role="status"]').attributes('aria-live')).toBe('polite');
    wrapper.unmount();
  });

  it('默认展示无权限说明、缺失权限示例并按优先级发出返回目标', async () => {
    const wrapper = mountPage({
      missingPermission: 'sys:user:list',
      lastAvailableRoute: '/roles',
      firstVisibleLeafRoute: '/users',
    });

    expect(wrapper.find('h1').text()).toBe('无权限访问');
    expect(wrapper.find('.page-description').text()).toBe(
      '当前账号缺少访问该页面所需的权限，例如 sys:user:list。如需访问，请联系管理员为你的角色授予对应权限。',
    );
    expect(wrapper.text()).not.toContain('修改密码');
    expect(wrapper.text()).not.toContain('当前账号暂无可访问的管理页面');

    await buttonByText(wrapper, '返回上一个可用页面').trigger('click');
    expect(wrapper.emitted('back')).toEqual([['/roles']]);
    wrapper.unmount();
  });

  it('无最近可用路由时回落到首个可见叶子菜单，无任何目标时禁用返回并展示原因', async () => {
    const fallback = mountPage({ firstVisibleLeafRoute: '/users' });
    await buttonByText(fallback, '返回上一个可用页面').trigger('click');
    expect(fallback.emitted('back')).toEqual([['/users']]);
    fallback.unmount();

    const disabled = mountPage();
    const back = buttonByText(disabled, '返回上一个可用页面');
    expect(back.attributes('disabled')).toBeDefined();
    expect(back.attributes('aria-disabled')).toBe('true');
    expect(back.attributes('aria-describedby')).toBe('forbidden-return-reason');
    expect(disabled.find('#forbidden-return-reason').text()).toBe('当前账号暂无可访问的管理页面');
    disabled.unmount();
  });

  it('无可见菜单时全屏展示说明与修改密码入口并禁用返回按钮', async () => {
    const wrapper = mountPage({
      hasVisibleMenus: false,
      missingPermission: 'sys:user:list',
      lastAvailableRoute: '/roles',
    });

    expect(wrapper.find('main').classes()).toContain('forbidden-page--fullscreen');
    expect(wrapper.find('.page-description').text()).toBe(
      '当前账号暂无可访问的管理菜单。你仍可修改本人密码或退出登录。',
    );
    const back = buttonByText(wrapper, '返回上一个可用页面');
    expect(back.attributes('disabled')).toBeDefined();
    expect(back.attributes('aria-disabled')).toBe('true');
    expect(back.attributes('aria-describedby')).toBe('forbidden-return-reason');
    expect(wrapper.find('#forbidden-return-reason').text()).toBe('当前账号暂无可访问的管理页面');
    expect(buttonByText(wrapper, '退出登录')).toBeDefined();

    await buttonByText(wrapper, '修改密码').trigger('click');
    expect(wrapper.emitted('change-password')).toHaveLength(1);
    wrapper.unmount();
  });

  it('退出登录打开确认框，默认焦点取消，Esc 关闭恢复焦点，确认发出退出事件', async () => {
    const wrapper = mountPage({ lastAvailableRoute: '/roles' });
    const trigger = buttonByText(wrapper, '退出登录');
    await trigger.trigger('click');

    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.attributes('aria-modal')).toBe('true');
    expect(dialog.find('h2').text()).toBe('退出登录？');
    expect(dialog.find('.dialog-body').text()).toBe('退出后当前会话将立即失效，需要重新登录才能继续使用。');
    expect(document.activeElement?.textContent?.trim()).toBe('取消');

    await dialog.trigger('keydown', { key: 'Escape' });
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect(document.activeElement).toBe(trigger.element);

    await trigger.trigger('click');
    const reopened = wrapper.find('[role="dialog"]');
    const dialogButtons = reopened.findAll('button');
    const confirm = dialogButtons.find((item) => item.text() === '退出登录')!;
    const cancel = dialogButtons.find((item) => item.text() === '取消')!;
    (confirm.element as HTMLButtonElement).focus();
    await reopened.trigger('keydown', { key: 'Tab' });
    expect(document.activeElement).toBe(cancel.element);

    await cancel.trigger('click');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);

    await trigger.trigger('click');
    const confirmAgain = wrapper
      .find('[role="dialog"]')
      .findAll('button')
      .find((item) => item.text() === '退出登录')!;
    await confirmAgain.trigger('click');
    expect(wrapper.emitted('logout')).toHaveLength(1);
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    wrapper.unmount();
  });
});
