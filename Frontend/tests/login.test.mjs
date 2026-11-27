import assert from 'node:assert/strict';
import test from 'node:test';
import { createLoginPayload, loginSchema, validateLogin } from '../src/login.js';

const valid = { email: 'minhanh@example.com', password: 'password123' };

test('login reports both missing credential fields', () => {
  assert.deepEqual(Object.keys(validateLogin({ email: '', password: '' }, 'candidate')), ['email', 'password']);
});

test('login accepts the two public account roles', () => {
  for (const accountType of ['candidate', 'employer']) {
    assert.deepEqual(validateLogin(valid, accountType), {});
    assert.equal(createLoginPayload(valid, accountType).accountType, accountType);
  }
});

test('login trims email without modifying the password', () => {
  assert.deepEqual(createLoginPayload({ email: '  minhanh@example.com  ', password: ' password ' }, 'employer'), {
    email: valid.email, password: ' password ', accountType: 'employer',
  });
});

test('login rejects invalid email and short passwords', () => {
  assert.ok(validateLogin({ ...valid, email: 'khong-phai-email' }, 'candidate').email);
  assert.ok(validateLogin({ ...valid, password: '12345' }, 'candidate').password);
  assert.deepEqual(validateLogin({ ...valid, password: '123456' }, 'candidate'), {});
});

test('login rejects unsupported roles and non-string passwords', () => {
  assert.ok(validateLogin(valid, 'admin').accountType);
  assert.throws(() => createLoginPayload(valid, 'admin'));
  assert.throws(() => createLoginPayload(valid, 'superuser'));
  assert.equal(loginSchema.safeParse({ ...valid, password: 123456, accountType: 'candidate' }).success, false);
});

test('login excludes unrelated fields from its payload', () => {
  const payload = createLoginPayload({ ...valid, fullName: 'Nguyễn Văn A', isAdmin: true }, 'candidate');
  assert.deepEqual(Object.keys(payload), ['email', 'password', 'accountType']);
});
