import { describe, expect, it } from 'vitest';

import {
  DEFAULT_PASSWORD_POLICY,
  PASSWORD_REQUIREMENT_TEXT,
  countPasswordCategories,
  evaluatePasswordPolicy,
} from '@/components/password-policy/passwordPolicy';

describe('密码策略纯函数', () => {
  it('默认策略为最小 8、最大 20、必需 3 类且需求文案与 UIUX 一致', () => {
    expect(DEFAULT_PASSWORD_POLICY).toEqual({
      minLength: 8,
      maxLength: 20,
      requiredCategories: 3,
    });
    expect(PASSWORD_REQUIREMENT_TEXT).toBe(
      '请设置符合当前安全策略的新密码；长度与字符类别要求以保存时的校验结果为准。',
    );
  });

  it('按大写、小写、数字、特殊字符四类统计密码字符类别', () => {
    expect(countPasswordCategories('Abcd1234')).toEqual({
      categories: 3,
      flags: { upper: true, lower: true, digit: true, special: false },
    });
    expect(countPasswordCategories('abcdefgh')).toEqual({
      categories: 1,
      flags: { upper: false, lower: true, digit: false, special: false },
    });
    expect(countPasswordCategories('Abcdefg!')).toEqual({
      categories: 3,
      flags: { upper: true, lower: true, digit: false, special: true },
    });
    expect(countPasswordCategories('密码Ab1!')).toEqual({
      categories: 4,
      flags: { upper: true, lower: true, digit: true, special: true },
    });
    expect(countPasswordCategories('Abcdefg ')).toEqual({
      categories: 2,
      flags: { upper: true, lower: true, digit: false, special: false },
    });
    expect(countPasswordCategories('Abcdefg\uFF11')).toEqual({
      categories: 3,
      flags: { upper: true, lower: true, digit: true, special: false },
    });
  });

  it('默认策略下 Abcd1234 合规、Abc123 长度不足、21 位超出上限、全小写类别不足', () => {
    expect(evaluatePasswordPolicy('Abcd1234', DEFAULT_PASSWORD_POLICY)).toMatchObject({
      length: 8,
      categories: 3,
      meetsMinLength: true,
      meetsMaxLength: true,
      meetsCategories: true,
      meetsPolicy: true,
    });
    expect(evaluatePasswordPolicy('Abc123')).toMatchObject({
      length: 6,
      meetsMinLength: false,
      meetsMaxLength: true,
      meetsPolicy: false,
    });
    expect(evaluatePasswordPolicy('Abcd12345678901234567')).toMatchObject({
      length: 21,
      meetsMinLength: true,
      meetsMaxLength: false,
      meetsPolicy: false,
    });
    expect(evaluatePasswordPolicy('abcdefgh')).toMatchObject({
      length: 8,
      categories: 1,
      meetsMinLength: true,
      meetsMaxLength: true,
      meetsCategories: false,
      meetsPolicy: false,
    });
  });

  it('按传入策略评估最小长度 10 的接受与拒绝', () => {
    const policy = { minLength: 10, maxLength: 20, requiredCategories: 3 };
    expect(evaluatePasswordPolicy('Abcd1234', policy).meetsPolicy).toBe(false);
    expect(evaluatePasswordPolicy('Abcd123456', policy).meetsPolicy).toBe(true);
  });
});
