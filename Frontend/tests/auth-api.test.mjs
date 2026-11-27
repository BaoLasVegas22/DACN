import assert from 'node:assert/strict';
import test from 'node:test';
import { AuthApiError, registerAccount, verifyEmail, loginAccount, getCurrentAccount, logoutAccount } from '../src/auth-api.js';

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

const user = { id: 'test-account-id', fullName: 'Nguyễn Văn A', email: payload.email, accountType: 'candidate' };
const loginPayload = { email: payload.email, password: payload.password, accountType: 'candidate' };

test('login posts validated credentials with CSRF and cookies and strips unexpected response fields', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push({ url, options });
    return url.endsWith('/csrf') ? json(csrf) : json({ message: 'Đăng nhập thành công.', user: { ...user, passwordHash: 'must-not-be-cached' } });
  });
  const result = await loginAccount({ ...loginPayload, email: ` ${payload.email} `, extra: 'discard' });
  assert.equal(calls[1].url, '/api/auth/login');
  assert.deepEqual(JSON.parse(calls[1].options.body), loginPayload);
  assert.equal(calls[1].options.headers['X-CSRF-TOKEN'], csrf.token);
  assert.equal(calls[1].options.credentials, 'same-origin');
  assert.deepEqual(result.user, user);
});

test('invalid login data never requests a CSRF token or submits credentials', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => { throw new Error('Unexpected request'); });
  await assert.rejects(loginAccount({ ...loginPayload, password: '', accountType: 'superadmin' }));
  assert.equal(mocked.mock.callCount(), 0);
});

for (const [code, status] of [['INVALID_CREDENTIALS', 401], ['EMAIL_NOT_VERIFIED', 403]]) {
  test(`login preserves ${code} for the form and does not retry`, async t => {
    const mocked = t.mock.method(globalThis, 'fetch', async url => url.endsWith('/csrf') ? json(csrf)
      : json({ code, message: 'Thông báo đăng nhập an toàn.', fieldErrors: {} }, status));
    await assert.rejects(loginAccount(loginPayload), error => error instanceof AuthApiError && error.code === code);
    assert.equal(mocked.mock.callCount(), 2);
  });
}

test('login refuses malformed successful responses', async t => {
  t.mock.method(globalThis, 'fetch', async url => url.endsWith('/csrf') ? json(csrf) : json({ message: 'OK' }));
  await assert.rejects(loginAccount(loginPayload), error => error.code === 'INVALID_RESPONSE');
});

test('current-account lookup keeps cookies, disables caching and returns only public profile fields', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => json({ ...user, passwordHash: 'discard' }));
  assert.deepEqual(await getCurrentAccount(), user);
  const [url, options] = mocked.mock.calls[0].arguments;
  assert.equal(url, '/api/auth/me');
  assert.equal(options.credentials, 'same-origin');
  assert.equal(options.cache, 'no-store');
});

test('expired or absent session returns null without treating infrastructure errors as a logout', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => json({ code: 'AUTHENTICATION_REQUIRED', message: 'Đăng nhập.' }, 401));
  assert.equal(await getCurrentAccount(), null);
  mocked.mock.mockImplementation(async () => json({ code: 'INTERNAL_ERROR', message: 'Thử lại.' }, 500));
  await assert.rejects(getCurrentAccount(), error => error.code === 'INTERNAL_ERROR');
});

test('logout gets a fresh CSRF token and uses POST with the authenticated cookie', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push({ url, options });
    return url.endsWith('/csrf') ? json(csrf) : json({ message: 'Đã đăng xuất.' });
  });
  await logoutAccount();
  assert.equal(calls[0].url, '/api/auth/csrf');
  assert.equal(calls[1].url, '/api/auth/logout');
  assert.equal(calls[1].options.method, 'POST');
  assert.equal(calls[1].options.credentials, 'same-origin');
  assert.equal(calls[1].options.headers['X-CSRF-TOKEN'], csrf.token);
});

test('logout propagates CSRF failure and does not report success', async t => {
  t.mock.method(globalThis, 'fetch', async url => url.endsWith('/csrf') ? json(csrf)
    : json({ code: 'CSRF_INVALID', message: 'Thử lại.' }, 403));
  await assert.rejects(logoutAccount(), error => error.code === 'CSRF_INVALID');
});
