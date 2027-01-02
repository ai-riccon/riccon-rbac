import { flushPromises, mount } from '@vue/test-utils';
import { nextTick } from 'vue';
import { afterEach, describe, expect, it, vi } from 'vitest';

import AuditFullAccountDialog from '@/views/audit/AuditFullAccountDialog.vue';
import AuditPagination from '@/views/audit/AuditPagination.vue';
import LoginAuditDetailDrawer from '@/views/audit/LoginAuditDetailDrawer.vue';
import LoginAuditFilter from '@/views/audit/LoginAuditFilter.vue';
import OperationAuditDetailDrawer from '@/views/audit/OperationAuditDetailDrawer.vue';
import OperationAuditFilter from '@/views/audit/OperationAuditFilter.vue';
import { fullAccount, loginItem, operationItem } from './testHelpers';

const originalClipboard = navigator.clipboard;

function mockClipboard(writeText: ReturnType<typeof vi.fn>): void {
  Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
}

function createTrigger(): HTMLButtonElement {
  const trigger = document.createElement('button');
  trigger.type = 'button';
  trigger.textContent = '打开详情';
  document.body.appendChild(trigger);
  trigger.focus();
  return trigger;
}

describe('P11 筛选、分页与完整账号弹窗组件', () => {
  afterEach(() => {
    vi.useRealTimers();
    Object.defineProperty(navigator, 'clipboard', { value: originalClipboard, configurable: true });
    document.body.innerHTML = '';
    document.body.style.overflow = '';
  });
  it('操作审计筛选表单渲染枚举中文标签并在查询/清除时发出事件', async () => {
    const filters = {
      startTime: '', endTime: '', operatorAccount: '', moduleType: 'ALL' as const,
      operationType: 'ALL' as const, resultStatus: 'ALL' as const,
    };
    const wrapper = mount(OperationAuditFilter, {
      props: { filters, loading: false, selectedConditions: [] },
    });
    expect(wrapper.text()).toContain('操作人账号');
    expect(wrapper.text()).toContain('操作时间降序，最新在前');
    expect(wrapper.text()).toContain('未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。');
    const moduleOptions = wrapper.find('#auditModuleFilter').findAll('option');
    expect(moduleOptions.map((option) => option.text())).toContain('审计日志');
    const operationOptions = wrapper.find('#auditOperationTypeFilter').findAll('option');
    expect(operationOptions.map((option) => option.text())).toContain('查看完整信息');

    await wrapper.find('#auditOperatorAccountFilter').setValue('admin');
    expect(wrapper.emitted('update:filters')?.at(-1)?.[0]).toMatchObject({ operatorAccount: 'admin' });
    await wrapper.findAll('button').find((button) => button.text() === '查询')!.trigger('click');
    await wrapper.findAll('button').find((button) => button.text() === '清除全部筛选')!.trigger('click');
    expect(wrapper.emitted('query')).toHaveLength(1);
    expect(wrapper.emitted('clear')).toHaveLength(1);
  });

  it('登录日志筛选表单渲染账号/事件/来源地址字段', async () => {
    const filters = {
      startTime: '', endTime: '', loginAccount: '', sourceIp: '',
      eventType: 'ALL' as const, resultStatus: 'ALL' as const,
    };
    const wrapper = mount(LoginAuditFilter, {
      props: { filters, loading: false, selectedConditions: [] },
    });
    expect(wrapper.text()).toContain('登录账号');
    expect(wrapper.text()).toContain('来源地址');
    const eventOptions = wrapper.find('#auditEventTypeFilter').findAll('option');
    expect(eventOptions.map((option) => option.text())).toContain('强制下线');
    await wrapper.find('#auditLoginAccountFilter').setValue('zhangsan');
    expect(wrapper.emitted('update:filters')?.at(-1)?.[0]).toMatchObject({ loginAccount: 'zhangsan' });
  });

  it('分页组件显示封顶与游标文案并禁用下一页', async () => {
    const wrapper = mount(AuditPagination, {
      props: {
        total: 10001,
        totalCapped: true,
        pageNum: 1,
        pageSize: 20,
        nextCursor: null,
        cursorMode: true,
        canPrevCursor: true,
        loading: false,
      },
    });
    expect(wrapper.text()).toContain('共 10,000+ 条（封顶）');
    expect(wrapper.text()).toContain('结果超过 10,000 条，已使用游标分页继续查看。');
    expect(wrapper.text()).toContain('已到末页');
    const nextButton = wrapper.findAll('button').find((button) => button.text().includes('下一页'))!;
    expect(nextButton.attributes('disabled')).toBeDefined();
    expect(wrapper.findAll('button').some((button) => button.text() === '上一页（游标）')).toBe(true);
    await wrapper.findAll('button').find((button) => button.text() === '回到第 1 页')!.trigger('click');
    expect(wrapper.emitted('reset')).toHaveLength(1);
  });

  it('完整账号弹窗展示加载、成功与错误状态且空值不展示', () => {
    const loading = mount(AuditFullAccountDialog, {
      props: { open: true, loading: true, data: null, error: '', info: '' },
    });
    expect(loading.text()).toContain('正在获取完整账号…');

    const success = mount(AuditFullAccountDialog, {
      props: {
        open: true,
        loading: false,
        data: fullAccount({ operatorAccount: null, loginAccount: 'zhangsan' }),
        error: '',
        info: '完整账号已显示；本次查看已记录操作审计（操作类型：查看完整信息）。',
      },
    });
    expect(success.text()).toContain('登录账号：zhangsan');
    expect(success.text()).not.toContain('操作人账号：');

    const error = mount(AuditFullAccountDialog, {
      props: {
        open: true,
        loading: false,
        data: null,
        error: '操作审计记录写入失败，未返回完整账号，请稍后重试。',
        info: '',
      },
    });
    expect(error.find('[role="alert"]').text()).toContain('操作审计记录写入失败');
    expect(error.text()).not.toContain('zhangsan');
  });

  it('操作审计详情支持复制当前脱敏 JSON 并给出成功/失败反馈', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    mockClipboard(writeText);
    const wrapper = mount(OperationAuditDetailDrawer, {
      props: {
        open: true,
        item: operationItem({
          changeBefore: '',
          changeAfter: '{"loginAccount":"t***5"}',
          extraInfo: '',
        }),
        canSensitive: false,
      },
      attachTo: document.body,
    });
    await nextTick();

    await wrapper.find('button[aria-label="复制变更后值 JSON"]').trigger('click');
    await flushPromises();
    expect(writeText).toHaveBeenCalledWith('{"loginAccount":"t***5"}');
    expect(wrapper.text()).toContain('已复制到剪贴板');
    expect(wrapper.find('[role="status"]').text()).toContain('已复制到剪贴板');

    await wrapper.find('button[aria-label="复制扩展信息 JSON"]').trigger('click');
    await flushPromises();
    expect(writeText).toHaveBeenLastCalledWith('无快照数据');

    writeText.mockRejectedValueOnce(new Error('denied'));
    await wrapper.find('button[aria-label="复制变更前值 JSON"]').trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('复制失败，请手动选择文本复制。');
    expect(wrapper.find('[role="alert"]').text()).toContain('复制失败');
    wrapper.unmount();
  });

  it('登录日志详情支持复制当前脱敏详情文本', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    mockClipboard(writeText);
    const wrapper = mount(LoginAuditDetailDrawer, {
      props: {
        open: true,
        item: loginItem({ loginAccount: 'z***n', operatorAccount: 'a***n', failureReason: '密码错误' }),
        canSensitive: true,
      },
      attachTo: document.body,
    });
    await nextTick();
    expect(wrapper.text()).not.toContain('zhangsan');
    const copyButton = wrapper.findAll('button').find((button) => button.text() === '复制详情文本');
    expect(copyButton).toBeDefined();
    await copyButton!.trigger('click');
    await flushPromises();
    const copied = String(writeText.mock.calls[0]?.[0] ?? '');
    expect(copied).toContain('登录账号：z***n');
    expect(copied).toContain('操作人账号：a***n');
    expect(copied).toContain('失败原因：密码错误');
    expect(copied).not.toContain('zhangsan');
    expect(wrapper.text()).toContain('已复制到剪贴板');
    wrapper.unmount();
  });

  it('操作与登录详情抽屉支持焦点移入、Tab 循环、Esc 关闭与焦点返回', async () => {
    const trigger = createTrigger();
    const operation = mount(OperationAuditDetailDrawer, {
      props: { open: false, item: operationItem(), canSensitive: true },
      attachTo: document.body,
    });
    await operation.setProps({ open: true });
    await nextTick();
    expect(document.activeElement).toBe(operation.find('[role="dialog"]').element);
    const operationButtons = operation.findAll('button');
    operationButtons.at(-1)!.element.focus();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true }));
    expect(document.activeElement).toBe(operationButtons[0]!.element);
    operationButtons[0]!.element.focus();
    document.dispatchEvent(new KeyboardEvent('keydown', {
      key: 'Tab', shiftKey: true, bubbles: true, cancelable: true,
    }));
    expect(document.activeElement).toBe(operationButtons.at(-1)!.element);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    expect(operation.emitted('close')).toHaveLength(1);
    await operation.setProps({ open: false });
    await nextTick();
    expect(document.activeElement).toBe(trigger);
    expect(document.body.style.overflow).not.toBe('hidden');
    operation.unmount();

    const login = mount(LoginAuditDetailDrawer, {
      props: { open: false, item: loginItem(), canSensitive: false },
      attachTo: document.body,
    });
    trigger.focus();
    await login.setProps({ open: true });
    await nextTick();
    expect(document.activeElement).toBe(login.find('[role="dialog"]').element);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    expect(login.emitted('close')).toHaveLength(1);
    await login.setProps({ open: false });
    await nextTick();
    expect(document.activeElement).toBe(trigger);
    login.unmount();
  });

  it('完整账号弹窗支持焦点移入、Tab 循环、Esc 关闭与焦点返回', async () => {
    const trigger = createTrigger();
    const wrapper = mount(AuditFullAccountDialog, {
      props: { open: false, loading: true, data: null, error: '', info: '' },
      attachTo: document.body,
    });
    await wrapper.setProps({ open: true });
    await nextTick();
    const dialog = wrapper.find('[role="dialog"]');
    expect(document.activeElement).toBe(dialog.element);
    const closeButton = wrapper.findAll('button').find((button) => button.text() === '关闭');
    expect(closeButton).toBeDefined();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true }));
    expect(document.activeElement).toBe(closeButton!.element);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    expect(wrapper.emitted('close')).toHaveLength(1);
    await wrapper.setProps({ open: false });
    await nextTick();
    expect(document.activeElement).toBe(trigger);
    wrapper.unmount();
  });

  it('两个详情抽屉复制失败提示持久保留，成功提示 4 秒后关闭且可手动关闭', async () => {
    vi.useFakeTimers();
    const writeText = vi.fn()
      .mockRejectedValueOnce(new Error('denied'))
      .mockResolvedValueOnce(undefined)
      .mockRejectedValueOnce(new Error('denied'));
    mockClipboard(writeText);
    const operation = mount(OperationAuditDetailDrawer, {
      props: {
        open: true,
        item: operationItem({ changeBefore: '{"before":1}', changeAfter: '{"after":2}', extraInfo: '' }),
        canSensitive: false,
      },
      attachTo: document.body,
    });
    await nextTick();

    await operation.find('button[aria-label="复制变更前值 JSON"]').trigger('click');
    await flushPromises();
    expect(operation.find('[role="alert"]').text()).toContain('复制失败，请手动选择文本复制。');
    await vi.advanceTimersByTimeAsync(4000);
    await nextTick();
    expect(operation.find('[role="alert"]').text()).toContain('复制失败，请手动选择文本复制。');
    expect(operation.text()).not.toContain('已复制到剪贴板');

    await operation.find('button[aria-label="关闭复制提示"]').trigger('click');
    await nextTick();
    expect(operation.find('[role="alert"]').exists()).toBe(false);

    await operation.find('button[aria-label="复制变更后值 JSON"]').trigger('click');
    await flushPromises();
    expect(operation.find('[role="status"]').text()).toContain('已复制到剪贴板');
    await vi.advanceTimersByTimeAsync(3999);
    await nextTick();
    expect(operation.find('[role="status"]').exists()).toBe(true);
    await vi.advanceTimersByTimeAsync(1);
    await nextTick();
    expect(operation.find('[role="status"]').exists()).toBe(false);
    operation.unmount();

    const login = mount(LoginAuditDetailDrawer, {
      props: { open: true, item: loginItem(), canSensitive: false },
      attachTo: document.body,
    });
    await nextTick();
    await login.findAll('button').find((button) => button.text() === '复制详情文本')!.trigger('click');
    await flushPromises();
    expect(login.find('[role="alert"]').text()).toContain('复制失败，请手动选择文本复制。');
    await vi.advanceTimersByTimeAsync(4000);
    await nextTick();
    expect(login.find('[role="alert"]').text()).toContain('复制失败，请手动选择文本复制。');
    await login.find('button[aria-label="关闭复制提示"]').trigger('click');
    await nextTick();
    expect(login.find('[role="alert"]').exists()).toBe(false);
    login.unmount();
  });

  it('嵌套覆盖层首次 Esc 只关闭最上层并将焦点返回下层触发元素，第二次 Esc 才关闭下层', async () => {
    const trigger = createTrigger();
    const drawer = mount(OperationAuditDetailDrawer, {
      props: { open: false, item: operationItem(), canSensitive: true },
      attachTo: document.body,
    });
    await drawer.setProps({ open: true });
    await nextTick();
    const fullAccountButton = drawer.findAll('button')
      .find((button) => button.text() === '查看完整操作人账号')!;
    fullAccountButton.element.focus();

    const modal = mount(AuditFullAccountDialog, {
      props: { open: false, loading: true, data: null, error: '', info: '' },
      attachTo: document.body,
    });
    await modal.setProps({ open: true });
    await nextTick();
    expect(document.activeElement).toBe(modal.find('[role="dialog"]').element);

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    await nextTick();
    expect(modal.emitted('close')).toHaveLength(1);
    expect(drawer.emitted('close')).toBeUndefined();

    await modal.setProps({ open: false });
    await nextTick();
    expect(document.activeElement).toBe(fullAccountButton.element);

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    await nextTick();
    expect(drawer.emitted('close')).toHaveLength(1);
    await drawer.setProps({ open: false });
    await nextTick();
    expect(document.activeElement).toBe(trigger);
    modal.unmount();
    drawer.unmount();
  });

  it('覆盖层关闭后恢复打开前滚动位置与 body overflow', async () => {
    let scrollX = 120;
    let scrollY = 340;
    const originalScrollX = Object.getOwnPropertyDescriptor(window, 'scrollX');
    const originalScrollY = Object.getOwnPropertyDescriptor(window, 'scrollY');
    const originalScrollTo = window.scrollTo;
    Object.defineProperty(window, 'scrollX', { configurable: true, get: () => scrollX });
    Object.defineProperty(window, 'scrollY', { configurable: true, get: () => scrollY });
    const scrollTo = vi.fn((x: number | ScrollToOptions, y?: number) => {
      if (typeof x === 'number') {
        scrollX = x;
        scrollY = y ?? scrollY;
      } else {
        scrollX = x.left ?? scrollX;
        scrollY = x.top ?? scrollY;
      }
    });
    Object.defineProperty(window, 'scrollTo', { configurable: true, value: scrollTo });
    const trigger = createTrigger();
    const drawer = mount(LoginAuditDetailDrawer, {
      props: { open: false, item: loginItem(), canSensitive: false },
      attachTo: document.body,
    });
    await drawer.setProps({ open: true });
    await nextTick();
    expect(document.body.style.overflow).toBe('hidden');
    scrollX = 0;
    scrollY = 0;
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    await drawer.setProps({ open: false });
    await nextTick();
    expect(scrollTo).toHaveBeenCalledWith(120, 340);
    expect(scrollX).toBe(120);
    expect(scrollY).toBe(340);
    expect(document.activeElement).toBe(trigger);
    expect(document.body.style.overflow).not.toBe('hidden');
    drawer.unmount();
    if (originalScrollX) Object.defineProperty(window, 'scrollX', originalScrollX);
    else delete (window as unknown as Record<string, unknown>).scrollX;
    if (originalScrollY) Object.defineProperty(window, 'scrollY', originalScrollY);
    else delete (window as unknown as Record<string, unknown>).scrollY;
    Object.defineProperty(window, 'scrollTo', { configurable: true, value: originalScrollTo });
  });
});
