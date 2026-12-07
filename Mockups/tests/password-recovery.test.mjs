import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';

function loadMockup() {
  const listeners = {};
  const fields = {};
  const element = () => ({ style: {}, appendChild() {}, setAttribute() {}, addEventListener() {}, classList: { contains: () => false } });
  const context = vm.createContext({
    document: {
      addEventListener: (name, handler) => (listeners[name] ||= []).push(handler),
      createElement: element, head: element(), body: element(),
      getElementById: id => fields[id] || null,
    },
    addEventListener() {}, setTimeout() {}, innerWidth: 1440, innerHeight: 900,
  });
  vm.runInContext(readFileSync(new URL('../assets/mockups.js', import.meta.url), 'utf8'), context);
  return { context, listeners, fields };
}

test('public account forms offer candidate and employer roles only', () => {
  const { context } = loadMockup();
  for (const mode of ['login', 'reg']) {
    const html = vm.runInContext(`S.am='${mode}'; S.lr='adm'; V.login()`, context);
    assert.match(html, /data-lr="cand" aria-pressed="true"/);
    assert.match(html, /data-lr="emp"/);
    assert.doesNotMatch(html, /Quản trị viên|data-lr="adm"/);
    assert.equal(vm.runInContext('S.lr', context), 'cand');
  }
  const html = readFileSync(new URL('../dang-nhap.html', import.meta.url), 'utf8');
  assert.doesNotMatch(html, /Quản trị viên|data-lr="adm"/);
});

test('recovery view asks for email only and explains the demo limit', () => {
  const { context } = loadMockup();
  const html = vm.runInContext("S.am='forgot'; V.login()", context);
  assert.match(html, /Quên mật khẩu/);
  assert.match(html, /class="recovery-form"/);
  assert.match(html, /type="email"[^>]*required/);
  assert.doesNotMatch(html, /type="password"/);
  assert.match(html, /không gửi email/);
  assert.match(html, /href="dang-nhap.html"/);
});

test('recovery rejects invalid input and confirms valid input without signing in', () => {
  const { context, listeners, fields } = loadMockup();
  let valid = false, focused = false;
  const form = { hidden: false, matches: selector => selector === '.recovery-form', reportValidity: () => valid };
  fields['recovery-status'] = { hidden: true, focus: () => { focused = true; } };
  const submit = () => listeners.submit.forEach(handler => handler({ target: form, preventDefault() {} }));
  submit();
  assert.equal(fields['recovery-status'].hidden, true);
  assert.equal(form.hidden, false);
  valid = true;
  submit();
  assert.equal(fields['recovery-status'].hidden, false);
  assert.equal(form.hidden, true);
  assert.equal(focused, true);
  assert.equal(vm.runInContext('S.user', context), null);
});
