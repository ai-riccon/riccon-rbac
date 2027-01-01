import { describe, expect, it } from 'vitest';

import {
  PASSWORD_CHANGE_CONFLICT_MESSAGE,
  PASSWORD_CHANGE_DEFAULT_DESCRIPTION,
  PASSWORD_CHANGE_EXPIRED_WARNING,
  PASSWORD_CHANGE_FAILED_MESSAGE,
  PASSWORD_CHANGE_NETWORK_ERROR_MESSAGE,
  PASSWORD_CHANGE_REPLAY_MESSAGE,
  PASSWORD_CHANGE_REQUIRED_WARNING,
  PASSWORD_CHANGE_RESTORED_MESSAGE,
  PASSWORD_CHANGE_SUCCESS_MESSAGE,
  buildSuccessMessage,
  forcedWarningMessage,
  resolveForcedReason,
  resolvePasswordChangeError,
  resolvePostChangePath,
  validatePasswordForm,
  validateSinglePasswordField,
} from '@/views/password/passwordFormat';

describe('P02 修改密码格式化与校验', () => {
  it('校验必填与两次新密码一致并返回字段错误', () => {
    expect(validatePasswordForm({ oldPassword: '', newPassword: '', confirmPassword: '' })).toEqual({
      oldPassword: '请输入原密码。',
      newPassword: '请输入新密码。',
      confirmPassword: '请输入确认新密码。',
    });
    expect(
      validatePasswordForm({
        oldPassword: 'Oldp1234',
        newPassword: 'Newp5678',
        confirmPassword: 'Other5678',
      }),
    ).toEqual({ confirmPassword: '两次输入的新密码不一致，请重新确认。' });
    expect(
      validatePasswordForm({
        oldPassword: 'Oldp1234',
        newPassword: 'Newp5678',
        confirmPassword: 'Newp5678',
      }),
    ).toEqual({});
    expect(
      validateSinglePasswordField(
        { oldPassword: '', newPassword: 'Newp5678', confirmPassword: 'Other5678' },
        'confirmPassword',
      ),
    ).toBe('两次输入的新密码不一致，请重新确认。');
  });

  it('110011/110012/110008-110010 映射到对应字段并给出修正方法', () => {
    expect(resolvePasswordChangeError(110011, '原密码不正确')).toMatchObject({
      message: '',
      fieldErrors: { oldPassword: '原密码不正确，请重新输入。' },
    });
    expect(resolvePasswordChangeError(110012, '两次输入的新密码不一致')).toMatchObject({
      message: '',
      fieldErrors: { confirmPassword: '两次输入的新密码不一致，请重新确认。' },
    });
    expect(resolvePasswordChangeError(110008, '密码长度不满足要求')).toMatchObject({
      message: '',
      fieldErrors: { newPassword: '密码长度不满足要求，请增加密码长度后重试。' },
    });
    expect(resolvePasswordChangeError(110009, '密码长度超出上限')).toMatchObject({
      message: '',
      fieldErrors: { newPassword: '密码长度超出上限，请缩短密码后重试。' },
    });
    expect(resolvePasswordChangeError(110010, '密码字符类别数量不足')).toMatchObject({
      message: '',
      fieldErrors: {
        newPassword: '密码字符类别数量不足，请补充大写字母、小写字母、数字或特殊字符后重试。',
      },
    });
  });

  it('100005/100006/100007/100500/网络异常映射到页内提示与重试标记', () => {
    expect(resolvePasswordChangeError(100005, '资源状态冲突')).toEqual({
      message: PASSWORD_CHANGE_CONFLICT_MESSAGE,
      fieldErrors: {},
      retryable: false,
    });
    expect(resolvePasswordChangeError(100006, '幂等键对应的请求参数不一致')).toMatchObject({
      message: '请求参数与上次提交不一致，请关闭后重新操作。',
      retryable: false,
    });
    expect(resolvePasswordChangeError(100007, '系统繁忙，请稍后重试')).toMatchObject({
      message: '系统繁忙，请稍后重试。',
      retryable: false,
    });
    expect(resolvePasswordChangeError(100500, '系统内部错误')).toMatchObject({
      message: '服务暂时不可用，请稍后重试；若持续出现请联系管理员。',
      retryable: false,
    });
    expect(resolvePasswordChangeError(-1, PASSWORD_CHANGE_NETWORK_ERROR_MESSAGE)).toEqual({
      message: PASSWORD_CHANGE_NETWORK_ERROR_MESSAGE,
      fieldErrors: {},
      retryable: true,
    });
    expect(resolvePasswordChangeError(999999, '')).toMatchObject({
      message: PASSWORD_CHANGE_FAILED_MESSAGE,
      retryable: false,
    });
  });

  it('强制改密与密码过期原因按优先级解析并返回对应警告文案', () => {
    expect(
      resolveForcedReason({ passwordChangeRequired: true, passwordExpired: false }),
    ).toBe('change-required');
    expect(
      resolveForcedReason({ passwordChangeRequired: false, passwordExpired: true }),
    ).toBe('expired');
    expect(
      resolveForcedReason({ passwordChangeRequired: true, passwordExpired: true }),
    ).toBe('expired');
    expect(
      resolveForcedReason({ passwordChangeRequired: false, passwordExpired: false }),
    ).toBeNull();
    expect(resolveForcedReason({ queryReason: 'change-required' })).toBe('change-required');
    expect(resolveForcedReason({ queryReason: 'expired' })).toBe('expired');
    expect(forcedWarningMessage('change-required')).toBe(PASSWORD_CHANGE_REQUIRED_WARNING);
    expect(forcedWarningMessage('expired')).toBe(PASSWORD_CHANGE_EXPIRED_WARNING);
    expect(PASSWORD_CHANGE_REQUIRED_WARNING).toBe(
      '首次登录或密码已被重置，请先修改密码。完成前仅可修改密码与退出登录。',
    );
    expect(PASSWORD_CHANGE_EXPIRED_WARNING).toBe(
      '密码已过期，请先修改密码。完成前仅可修改密码与退出登录。',
    );
  });

  it('成功/重放文案与强制模式恢复后续跳转落点符合契约', () => {
    expect(PASSWORD_CHANGE_DEFAULT_DESCRIPTION).toBe(
      '修改本人密码；修改成功后当前会话保持有效，你的其他在线会话将立即失效。',
    );
    expect(buildSuccessMessage(false, false)).toBe(PASSWORD_CHANGE_SUCCESS_MESSAGE);
    expect(buildSuccessMessage(true, false)).toBe(
      `${PASSWORD_CHANGE_SUCCESS_MESSAGE}${PASSWORD_CHANGE_RESTORED_MESSAGE}`,
    );
    expect(buildSuccessMessage(true, true)).toBe(PASSWORD_CHANGE_REPLAY_MESSAGE);
    expect(resolvePostChangePath('/users?page=1', true)).toBe('/users?page=1');
    expect(resolvePostChangePath(null, true)).toBe('/');
    expect(resolvePostChangePath('//evil.example', true)).toBe('/');
    expect(resolvePostChangePath('https://evil.example', true)).toBe('/');
    expect(resolvePostChangePath('/login', true)).toBe('/');
    expect(resolvePostChangePath('/password', true)).toBe('/');
    expect(resolvePostChangePath('/users', false)).toBeNull();
  });
});
