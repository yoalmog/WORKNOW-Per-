export type AuthInput = {
  email: string;
  password: string;
  fullName?: string;
  mode: 'sign_in' | 'sign_up';
};

export type AuthValidation = {
  email: string;
  password: string;
  fullName: string;
};

export function normalizeEmail(value: string): string {
  return value.trim().toLowerCase();
}

export function validateAuthInput(input: AuthInput): AuthValidation {
  const errors: AuthValidation = { email: '', password: '', fullName: '' };
  const email = normalizeEmail(input.email);

  if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = 'Enter a valid email address.';
  }
  if (input.password.length < 8) {
    errors.password = 'Password must contain at least 8 characters.';
  }
  if (input.mode === 'sign_up' && (input.fullName ?? '').trim().length < 2) {
    errors.fullName = 'Enter your full name.';
  }
  return errors;
}

export function hasAuthValidationErrors(errors: AuthValidation): boolean {
  return Boolean(errors.email || errors.password || errors.fullName);
}
