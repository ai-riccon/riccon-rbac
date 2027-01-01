import { describe, expect, it } from 'vitest';

import { BusinessError } from '@/api/http';
import { mapLoginError } from '@/views/login/loginErrorMessages';
import { validateLoginForm, type LoginFormValues } from '@/views/login/loginValidation';

const validValues: LoginFormValues = {
  loginAccount: 'zhangsan',
  password: 'secret-value',
  captchaCode: 'AB12',
  agreed: true,
};

describe('登录表单校验', () => {
  it('必填项均为空时返回四条明确错误文案', () => {
    const errors = validateLoginForm({
      loginAccount: '',
      password: '',
      captchaCode: '',
      agreed: false,
    });

    expect(errors).toEqual({
      loginAccount: '请输入登录账号。',
      password: '请输入密码。',
      captchaCode: '请输入图形验证码。',
      agreed: '请先阅读并勾选同意《个人信息处理告知》。',
    });
  });

  it('仅空白账号与验证码按空值处理，全部填写且勾选时无错误', () => {
    const whitespaceErrors = validateLoginForm({
      ...validValues,
      loginAccount: '   ',
      captchaCode: '   ',
    });

    expect(whitespaceErrors).toEqual({
      loginAccount: '请输入登录账号。',
      captchaCode: '请输入图形验证码。',
    });
    expect(validateLoginForm(validValues)).toEqual({});
  });
});

describe('登录错误码文案与动作映射', () => {
  it('110001 提示验证码失效并清空验证码刷新', () => {
    expect(mapLoginError(new BusinessError(110001, '验证码无效或已过期', 't'))).toEqual({
      message: '验证码无效或已过期，请重新输入并刷新验证码。',
      action: 'clearCaptchaAndRefresh',
    });
  });

  it('110002 提示账号或密码错误并清空密码与验证码刷新', () => {
    expect(mapLoginError(new BusinessError(110002, '账号或密码错误', 't'))).toEqual({
      message: '账号或密码错误，请重新输入。',
      action: 'clearPasswordCaptchaAndRefresh',
    });
  });

  it('110003 提示账号停用并清空验证码刷新', () => {
    expect(mapLoginError(new BusinessError(110003, '账号已停用', 't'))).toEqual({
      message: '账号已停用，请联系管理员。',
      action: 'clearCaptchaAndRefresh',
    });
  });

  it('110004 解析剩余分钟并清空验证码刷新', () => {
    expect(mapLoginError(new BusinessError(110004, '账号已锁定，剩余 12 分钟', 't'))).toEqual({
      message: '账号已锁定，剩余 12 分钟，请稍后再试。',
      action: 'clearCaptchaAndRefresh',
    });
  });

  it('110005 提示请求过于频繁并保留所有输入与当前验证码', () => {
    expect(mapLoginError(new BusinessError(110005, '请求过于频繁，请稍后重试', 't'))).toEqual({
      message: '请求过于频繁，请稍后重试。',
      action: 'preserveAll',
    });
  });

  it('100007 与 100500 使用系统繁忙与服务不可用文案', () => {
    expect(mapLoginError(new BusinessError(100007, '系统繁忙，请稍后重试', 't'))).toEqual({
      message: '系统繁忙，请稍后重试。',
      action: 'preserveAll',
    });
    expect(mapLoginError(new BusinessError(100500, '系统内部错误', 't'))).toEqual({
      message: '服务暂时不可用，请稍后重试；若持续出现请联系管理员。',
      action: 'preserveAll',
    });
  });

  it('网络异常映射为可重试的提示', () => {
    expect(mapLoginError(new Error('Network Error'))).toEqual({
      message: '网络异常，未能完成请求。请检查网络后重试。',
      action: 'preserveAll',
    });
  });
});
