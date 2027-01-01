import { describe, expect, it } from 'vitest';

import {
  SECURITY_POLICY_CONFLICT_MESSAGE,
  SECURITY_POLICY_DEFAULTS,
  SECURITY_POLICY_FIELD_DEFINITIONS,
  SECURITY_POLICY_FORBIDDEN_MESSAGE,
  SECURITY_POLICY_GROUPS,
  SECURITY_POLICY_LOAD_FAILED_MESSAGE,
  SECURITY_POLICY_READONLY_MESSAGE,
  SECURITY_POLICY_REPLAY_MESSAGE,
  SECURITY_POLICY_SAVE_FAILED_MESSAGE,
  SECURITY_POLICY_SUCCESS_MESSAGE,
  createFormValues,
  parseServerFieldErrors,
  resolveSecurityPolicyWriteError,
  toUpdateRequest,
  validateSecurityPolicyField,
  validateSecurityPolicyForm,
} from '@/views/security-policy/securityPolicyFormat';

const VALID_VALUES = createFormValues(SECURITY_POLICY_DEFAULTS);

describe('P08 安全策略格式化与校验', () => {
  it('字段定义覆盖 3 组 9 项参数、范围与默认值及固定文案', () => {
    expect(SECURITY_POLICY_FIELD_DEFINITIONS).toHaveLength(9);
    expect(SECURITY_POLICY_GROUPS.map((group) => group.title)).toEqual([
      '密码策略',
      '会话与验证码',
      '登录保护',
    ]);
    expect(SECURITY_POLICY_GROUPS.map((group) => group.fields.length)).toEqual([4, 3, 2]);
    expect(SECURITY_POLICY_FIELD_DEFINITIONS.map((field) => field.field)).toEqual([
      'passwordMinLength',
      'passwordMaxLength',
      'passwordRequiredCategories',
      'passwordExpireDays',
      'sessionIdleMinutes',
      'sessionAbsoluteHours',
      'captchaExpireMinutes',
      'loginFailThreshold',
      'loginLockMinutes',
    ]);
    const minLength = SECURITY_POLICY_FIELD_DEFINITIONS[0];
    expect(minLength).toMatchObject({
      label: '密码最小长度',
      min: 6,
      max: 20,
      defaultValue: 8,
      hint: '个字符，范围 6 至 20，默认 8',
    });
    expect(SECURITY_POLICY_FIELD_DEFINITIONS[3]).toMatchObject({
      label: '密码有效期',
      hint: '天，范围 1 至 365，默认 90',
    });
    expect(SECURITY_POLICY_DEFAULTS).toEqual({
      passwordMinLength: 8,
      passwordMaxLength: 20,
      passwordRequiredCategories: 3,
      passwordExpireDays: 90,
      sessionIdleMinutes: 30,
      sessionAbsoluteHours: 8,
      captchaExpireMinutes: 5,
      loginFailThreshold: 5,
      loginLockMinutes: 15,
      version: 0,
    });
    expect(SECURITY_POLICY_FORBIDDEN_MESSAGE).toBe(
      '无权限访问。当前账号缺少安全策略查看权限（sys:security-policy:view）。',
    );
    expect(SECURITY_POLICY_LOAD_FAILED_MESSAGE).toBe(
      '安全策略加载失败。请稍后重试，或联系管理员检查服务状态。',
    );
    expect(SECURITY_POLICY_READONLY_MESSAGE).toBe(
      '只读模式：当前账号仅有查看权限（sys:security-policy:view），修改入口已隐藏，表单字段为只读。',
    );
    expect(SECURITY_POLICY_SUCCESS_MESSAGE).toBe(
      '安全策略已保存，新策略已立即生效，变更已记录审计。',
    );
    expect(SECURITY_POLICY_SAVE_FAILED_MESSAGE).toBe('保存失败；你的输入已保留，请按提示修正后重试。');
    expect(SECURITY_POLICY_CONFLICT_MESSAGE).toBe(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
    );
    expect(SECURITY_POLICY_REPLAY_MESSAGE).toBe('该请求已处理（重放响应），未重复执行操作。');
  });

  it('表单校验覆盖非整数、范围越界、最小长度大于最大长度与合法边界', () => {
    expect(validateSecurityPolicyForm(VALID_VALUES)).toEqual({});

    expect(validateSecurityPolicyForm({ ...VALID_VALUES, passwordMinLength: 'abc' })).toEqual({
      passwordMinLength: '密码最小长度必须为整数，请输入范围内的整数。',
    });
    expect(validateSecurityPolicyForm({ ...VALID_VALUES, passwordMinLength: '8.5' })).toEqual({
      passwordMinLength: '密码最小长度必须为整数，请输入范围内的整数。',
    });
    expect(validateSecurityPolicyForm({ ...VALID_VALUES, passwordMinLength: '' })).toEqual({
      passwordMinLength: '密码最小长度必须为整数，请输入范围内的整数。',
    });
    expect(validateSecurityPolicyForm({ ...VALID_VALUES, passwordMinLength: '5' })).toEqual({
      passwordMinLength: '密码最小长度须在 6 至 20 范围内，请调整后重试。',
    });
    expect(validateSecurityPolicyForm({ ...VALID_VALUES, passwordExpireDays: '0' })).toEqual({
      passwordExpireDays: '密码有效期须在 1 至 365 范围内，请调整后重试。',
    });
    expect(validateSecurityPolicyForm({ ...VALID_VALUES, loginLockMinutes: '61' })).toEqual({
      loginLockMinutes: '登录锁定时长须在 1 至 60 范围内，请调整后重试。',
    });
    expect(
      validateSecurityPolicyForm({
        ...VALID_VALUES,
        passwordMinLength: '10',
        passwordMaxLength: '8',
      }),
    ).toEqual({
      passwordMaxLength: '密码最小长度不能大于密码最大长度，请调整后重试。',
    });
    expect(
      validateSecurityPolicyForm({
        ...VALID_VALUES,
        passwordMinLength: '6',
        passwordMaxLength: '8',
        passwordRequiredCategories: '2',
        passwordExpireDays: '1',
        sessionIdleMinutes: '5',
        sessionAbsoluteHours: '1',
        captchaExpireMinutes: '1',
        loginFailThreshold: '3',
        loginLockMinutes: '1',
      }),
    ).toEqual({});
  });

  it('单字段校验返回对应字段错误并支持边界值', () => {
    expect(validateSecurityPolicyField(VALID_VALUES, 'passwordMinLength')).toBeUndefined();
    expect(
      validateSecurityPolicyField({ ...VALID_VALUES, sessionIdleMinutes: '121' }, 'sessionIdleMinutes'),
    ).toBe('会话空闲有效期须在 5 至 120 范围内，请调整后重试。');
    expect(
      validateSecurityPolicyField(
        { ...VALID_VALUES, passwordMinLength: '10', passwordMaxLength: '8' },
        'passwordMaxLength',
      ),
    ).toBe('密码最小长度不能大于密码最大长度，请调整后重试。');
  });

  it('toUpdateRequest 原样输出 9 项 camelCase 整数与 version', () => {
    expect(toUpdateRequest(VALID_VALUES, 3)).toEqual({
      passwordMinLength: 8,
      passwordMaxLength: 20,
      passwordRequiredCategories: 3,
      passwordExpireDays: 90,
      sessionIdleMinutes: 30,
      sessionAbsoluteHours: 8,
      captchaExpireMinutes: 5,
      loginFailThreshold: 5,
      loginLockMinutes: 15,
      version: 3,
    });
  });

  it('解析 110013 服务端消息并落到对应字段，保留原始消息', () => {
    const serverMessage =
      '安全策略参数不合法：passwordMinLength 不得大于 passwordMaxLength；passwordExpireDays 须在 1 至 365 范围内';

    const fieldErrors = parseServerFieldErrors(serverMessage);

    expect(fieldErrors).toEqual({
      passwordMinLength: serverMessage,
      passwordMaxLength: serverMessage,
      passwordExpireDays: serverMessage,
    });
    expect(parseServerFieldErrors('安全策略参数不合法')).toEqual({});
    expect(parseServerFieldErrors(undefined)).toEqual({});
  });

  it('写入错误码映射覆盖 110013、100005、100006、110006/110007、100007/100500 与网络异常', () => {
    const serverDetail = '安全策略参数不合法：passwordExpireDays 须在 1 至 365 范围内';
    const validationError = resolveSecurityPolicyWriteError(110013, serverDetail);
    expect(validationError.message).toBe(serverDetail);
    expect(validationError.showRefresh).toBe(false);
    expect(validationError.fieldErrors).toEqual({ passwordExpireDays: serverDetail });

    const conflictError = resolveSecurityPolicyWriteError(100005, '资源状态冲突');
    expect(conflictError.message).toBe(SECURITY_POLICY_CONFLICT_MESSAGE);
    expect(conflictError.showRefresh).toBe(true);

    expect(resolveSecurityPolicyWriteError(100006, '').message).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(resolveSecurityPolicyWriteError(110006, '').message).toBe('密码已过期，请先修改密码。');
    expect(resolveSecurityPolicyWriteError(110007, '').message).toBe('须先修改密码后再继续操作。');
    expect(resolveSecurityPolicyWriteError(100007, '').message).toBe('系统繁忙，请稍后重试。');
    expect(resolveSecurityPolicyWriteError(100500, '').message).toBe(
      '服务暂时不可用，请稍后重试；若持续出现请联系管理员。',
    );
    expect(resolveSecurityPolicyWriteError(-1, '').message).toBe(
      '网络异常，未能完成请求。请检查网络后重试。',
    );
    expect(resolveSecurityPolicyWriteError(999999, '').message).toBe(SECURITY_POLICY_SAVE_FAILED_MESSAGE);
  });
});
