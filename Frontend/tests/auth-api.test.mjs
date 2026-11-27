import assert from 'node:assert/strict';
import test from 'node:test';
import { AuthApiError, registerAccount, verifyEmail } from '../src/auth-api.js';

const payload = { fullName: 'Nguyễn Văn A', email: 'a@example.com', password: 'password123', accountType: 'candidate' };
const csrf = { token: 'test-session-csrf', headerName: 'X-CSRF-TOKEN' };
const json = (data, status = 200) => new Response(JSON.stringify(data), { status, headers: { 'Content-Type': 'application/json' } });

test('registers with a session-backed CSRF token and includes cookies', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push({ url, options });
    return calls.length === 1 ? json(csrf) : json({ message: 'Check email', verificationRequired: true }, 201);
  });
  await registerAccount(payload);
  assert.equal(calls[0].url, '/api/auth/csrf');
  assert.equal(calls[1].url, '/api/auth/register');
  assert.equal(calls[1].options.credentials, 'same-origin');
  assert.equal(calls[1].options.headers['X-CSRF-TOKEN'], csrf.token);
  assert.deepEqual(JSON.parse(calls[1].options.body), payload);
});

test('exposes safe duplicate-email validation errors to the form', async t => {
  t.mock.method(globalThis, 'fetch', async url => url.endsWith('/csrf') ? json(csrf) : json({
    code: 'EMAIL_ALREADY_REGISTERED', message: 'Email đã được đăng ký.', fieldErrors: { email: 'Chọn email khác.' },
  }, 409));
  await assert.rejects(registerAccount(payload), error => error instanceof AuthApiError
    && error.code === 'EMAIL_ALREADY_REGISTERED' && error.fieldErrors.email === 'Chọn email khác.');
});

test('does not submit when the CSRF response is invalid', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => json({ token: 'invalid' }));
  await assert.rejects(registerAccount(payload), error => error.code === 'INVALID_CSRF_RESPONSE');
  assert.equal(mocked.mock.callCount(), 1);
});

test('invalid registration data is rejected before requesting a session', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => { throw new Error('Unexpected request'); });
  await assert.rejects(registerAccount({ ...payload, accountType: 'admin' }));
  assert.equal(mocked.mock.callCount(), 0);
});

test('handles unavailable backend without exposing internal response text', async t => {
  t.mock.method(globalThis, 'fetch', async () => new Response('internal-proxy-details', { status: 502 }));
  await assert.rejects(registerAccount(payload), error => error.code === 'SERVER_ERROR' && !error.message.includes('internal-proxy-details'));
});

test('verification posts the token in JSON rather than putting it in a URL', async t => {
  const calls = [];
  const token = 'a'.repeat(43);
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push({ url, options });
    return url.endsWith('/csrf') ? json(csrf) : json({ message: 'Email verified' });
  });
  await verifyEmail(token);
  assert.equal(calls[1].url, '/api/auth/verify-email');
  assert.deepEqual(JSON.parse(calls[1].options.body), { token });
});

test('invalid verification links do not make a network request', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => { throw new Error('Unexpected request'); });
  await assert.rejects(verifyEmail('bad-token'), error => error.code === 'INVALID_VERIFICATION_TOKEN');
  assert.equal(mocked.mock.callCount(), 0);
});

test('expired verification errors are preserved for display', async t => {
  t.mock.method(globalThis, 'fetch', async url => url.endsWith('/csrf') ? json(csrf)
    : json({ code: 'VERIFICATION_TOKEN_EXPIRED', message: 'Liên kết đã hết hạn.', fieldErrors: {} }, 400));
  await assert.rejects(verifyEmail('a'.repeat(43)), error => error.code === 'VERIFICATION_TOKEN_EXPIRED');
});
