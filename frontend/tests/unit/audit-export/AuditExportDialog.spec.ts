import { mount } from '@vue/test-utils';
import { nextTick } from 'vue';
import { afterEach, describe, expect, it } from 'vitest';

import AuditExportDialog from '@/views/audit/AuditExportDialog.vue';

function mountDialog(overrides: Partial<{
  open: boolean;
  tab: 'operation' | 'login';
  startTime: string;
  endTime: string;
  summary: string;
  loading: boolean;
  error: string;
}> = {}) {
  return mount(AuditExportDialog, {
    props: {
      open: true,
      tab: 'operation',
      startTime: '',
      endTime: '',
      summary: '未设置筛选条件：导出当前全部在线保留期内的记录',
      loading: false,
      error: '',
      ...overrides,
    },
    attachTo: document.body,
  });
}

describe('审计导出确认弹窗组件', () => {
  afterEach(() => {
    document.body.innerHTML = '';
    document.body.style.overflow = '';
  });

  it('操作审计确认框展示标题正文与取消/导出按钮且默认焦点在取消', async () => {
    const trigger = document.createElement('button');
    trigger.textContent = '导出 CSV';
    document.body.appendChild(trigger);
    trigger.focus();
    const wrapper = mountDialog();
    await nextTick();

    expect(wrapper.find('[role="dialog"]').text()).toContain('导出操作审计记录？');
    expect(wrapper.text()).toContain(
      '将按当前筛选条件导出匹配的记录（CSV）：未设置筛选条件：导出当前全部在线保留期内的记录。'
        + '导出文件保留完整操作人账号；开始导出即尝试写入导出成功审计，写入失败时不开始导出；'
        + '若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。');
    const buttons = wrapper.findAll('button');
    expect(buttons.map((button) => button.text())).toEqual(['取消', '导出 CSV']);
    expect(document.activeElement).toBe(buttons[0].element);

    await buttons[0].trigger('click');
    expect(wrapper.emitted('close')).toHaveLength(1);
    wrapper.unmount();
  });

  it('登录日志确认框展示登录账号保留与强制下线账号说明', () => {
    const wrapper = mountDialog({ tab: 'login', summary: '登录账号：zhangsan' });

    expect(wrapper.text()).toContain('导出登录日志？');
    expect(wrapper.text()).toContain(
      '将按当前筛选条件导出匹配的记录（CSV）：登录账号：zhangsan。'
        + '导出文件保留完整登录账号与强制下线操作人账号；开始导出即尝试写入导出成功审计，写入失败时不开始导出；'
        + '若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。');
    wrapper.unmount();
  });

  it('单边时间在对应字段提示且不发出确认请求', async () => {
    const wrapper = mountDialog({ startTime: '2026-12-02T00:00', endTime: '' });
    await nextTick();
    expect(wrapper.text()).toContain('开始时间与结束时间必须同时提供或同时省略。');
    const confirm = wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!;
    await confirm.trigger('click');
    expect(wrapper.emitted('confirm')).toBeUndefined();
    wrapper.unmount();
  });

  it('倒置或超过 366 天时间范围提示非法且不发出确认请求', async () => {
    const wrapper = mountDialog({
      startTime: '2026-12-03T00:00',
      endTime: '2026-12-02T00:00',
    });
    await nextTick();
    expect(wrapper.text()).toContain('时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。');
    const confirm = wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!;
    await confirm.trigger('click');
    expect(wrapper.emitted('confirm')).toBeUndefined();
    wrapper.unmount();
  });

  it('合法筛选确认时发出 confirm 事件', async () => {
    const wrapper = mountDialog({
      startTime: '2026-12-02T00:00',
      endTime: '2026-12-03T00:00',
      summary: '开始时间：2026-12-02T00:00；结束时间：2026-12-03T00:00',
    });
    await nextTick();

    const confirm = wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!;
    await confirm.trigger('click');

    expect(wrapper.text()).not.toContain('开始时间与结束时间必须同时提供或同时省略。');
    expect(wrapper.emitted('confirm')).toHaveLength(1);
    wrapper.unmount();
  });

  it('进度状态显示流式导出提示并禁用重复提交与关闭', async () => {
    const wrapper = mountDialog({ loading: true, open: true });
    await nextTick();

    expect(wrapper.find('#auditExportDialogTitle').text()).toBe('正在导出 CSV');
    expect(wrapper.find('[role="status"]').text())
      .toContain('正在按筛选条件查询并流式生成文件，耗时取决于记录数量，请勿关闭页面。');
    expect(wrapper.find('[role="dialog"]').attributes('aria-busy')).toBe('true');
    const actionButtons = wrapper.findAll('button');
    expect(actionButtons.length).toBeGreaterThan(0);
    expect(actionButtons.every((button) => button.attributes('disabled') !== undefined)).toBe(true);
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }));
    expect(wrapper.emitted('close')).toBeUndefined();
    wrapper.unmount();
  });

  it('错误状态持久展示错误与重试/关闭入口', async () => {
    const wrapper = mountDialog({
      loading: false,
      error: '导出并发超限，请稍后重试。',
    });
    await nextTick();

    expect(wrapper.find('[role="alert"]').text()).toBe('导出并发超限，请稍后重试。');
    const retry = wrapper.findAll('button').find((button) => button.text() === '重试')!;
    await retry.trigger('click');
    expect(wrapper.emitted('confirm')).toHaveLength(1);
    const close = wrapper.findAll('button').find((button) => button.text() === '关闭')!;
    await close.trigger('click');
    expect(wrapper.emitted('close')).toHaveLength(1);
    wrapper.unmount();
  });
});
