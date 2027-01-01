export type LoginFormField = 'loginAccount' | 'password' | 'captchaCode' | 'agreed';

export interface LoginFormValues {
  loginAccount: string;
  password: string;
  captchaCode: string;
  agreed: boolean;
}

export type LoginFormErrors = Partial<Record<LoginFormField, string>>;

export function validateLoginForm(values: LoginFormValues): LoginFormErrors {
  const errors: LoginFormErrors = {};
  if (values.loginAccount.trim().length === 0) {
    errors.loginAccount = '请输入登录账号。';
  }
  if (values.password.length === 0) {
    errors.password = '请输入密码。';
  }
  if (values.captchaCode.trim().length === 0) {
    errors.captchaCode = '请输入图形验证码。';
  }
  if (!values.agreed) {
    errors.agreed = '请先阅读并勾选同意《个人信息处理告知》。';
  }
  return errors;
}

export function validateSingleField(values: LoginFormValues, field: LoginFormField): string | undefined {
  return validateLoginForm(values)[field];
}
