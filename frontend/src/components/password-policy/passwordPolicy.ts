export interface PasswordPolicySpec {
  minLength: number;
  maxLength: number;
  requiredCategories: number;
}

export interface PasswordCategoryFlags {
  upper: boolean;
  lower: boolean;
  digit: boolean;
  special: boolean;
}

export interface PasswordPolicyEvaluation {
  length: number;
  categories: number;
  flags: PasswordCategoryFlags;
  meetsMinLength: boolean;
  meetsMaxLength: boolean;
  meetsCategories: boolean;
  meetsPolicy: boolean;
}

export const DEFAULT_PASSWORD_POLICY: PasswordPolicySpec = {
  minLength: 8,
  maxLength: 20,
  requiredCategories: 3,
};

export const PASSWORD_REQUIREMENT_TEXT =
  '请设置符合当前安全策略的新密码；长度与字符类别要求以保存时的校验结果为准。';

const UPPER_PATTERN = /^[\p{Lu}\p{Lt}]$/u;
const LOWER_PATTERN = /^\p{Ll}$/u;
const DIGIT_PATTERN = /^\p{Nd}$/u;
const LETTER_PATTERN = /^\p{L}$/u;
const SPACE_OR_CONTROL_PATTERN = /^[\s\p{Z}\p{Cc}\p{Cf}]$/u;

/**
 * 统计密码包含的字符类别数：大写、小写、数字（Unicode 十进制数字）与可见特殊字符，
 * 字母（含汉字）与空白/控制/格式字符不计入特殊字符（与后端 IF-AUTH-10 口径一致）。
 */
export function countPasswordCategories(password: string): {
  categories: number;
  flags: PasswordCategoryFlags;
} {
  const flags: PasswordCategoryFlags = { upper: false, lower: false, digit: false, special: false };
  for (const character of Array.from(password)) {
    if (UPPER_PATTERN.test(character)) {
      flags.upper = true;
    } else if (LOWER_PATTERN.test(character)) {
      flags.lower = true;
    } else if (DIGIT_PATTERN.test(character)) {
      flags.digit = true;
    } else if (
      !LETTER_PATTERN.test(character) &&
      !SPACE_OR_CONTROL_PATTERN.test(character)
    ) {
      flags.special = true;
    }
  }
  const categories = [flags.upper, flags.lower, flags.digit, flags.special].filter(Boolean).length;
  return { categories, flags };
}

/**
 * 按给定安全策略评估密码长度与字符类别实时提示；仅作前端体验提示，最终以服务端校验结果为准。
 */
export function evaluatePasswordPolicy(
  password: string,
  policy: PasswordPolicySpec = DEFAULT_PASSWORD_POLICY,
): PasswordPolicyEvaluation {
  const length = Array.from(password).length;
  const { categories, flags } = countPasswordCategories(password);
  const meetsMinLength = length >= policy.minLength;
  const meetsMaxLength = length <= policy.maxLength;
  const meetsCategories = categories >= policy.requiredCategories;
  return {
    length,
    categories,
    flags,
    meetsMinLength,
    meetsMaxLength,
    meetsCategories,
    meetsPolicy: meetsMinLength && meetsMaxLength && meetsCategories,
  };
}
