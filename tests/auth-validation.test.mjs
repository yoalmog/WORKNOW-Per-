import test from 'node:test';
import assert from 'node:assert/strict';
import { normalizeEmail, validateAuthInput, hasAuthValidationErrors } from '../src/domain/authValidation.ts';

test('email normalization trims whitespace and lowercases', () => {
  assert.equal(normalizeEmail('  USER@Example.COM  '), 'user@example.com');
});

test('sign in requires valid email and an eight-character password', () => {
  const errors = validateAuthInput({ email: 'bad-email', password: '1234567', mode: 'sign_in' });
  assert.ok(errors.email);
  assert.ok(errors.password);
  assert.equal(hasAuthValidationErrors(errors), true);
});

test('sign up requires a full name', () => {
  const errors = validateAuthInput({ email: 'person@example.com', password: 'password123', fullName: ' ', mode: 'sign_up' });
  assert.ok(errors.fullName);
  assert.equal(errors.email, '');
  assert.equal(errors.password, '');
});

test('valid sign up input passes validation', () => {
  const errors = validateAuthInput({ email: 'person@example.com', password: 'password123', fullName: 'Ana Pérez', mode: 'sign_up' });
  assert.equal(hasAuthValidationErrors(errors), false);
});
