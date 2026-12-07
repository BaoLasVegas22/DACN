import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';

function loadNavigation() {
  const element = () => ({ style: {}, appendChild() {}, setAttribute() {}, addEventListener() {}, classList: { contains: () => false } });
  const context = vm.createContext({
    document: { addEventListener() {}, createElement: element, head: element(), body: element(), getElementById: () => null },
    addEventListener() {}, setTimeout() {}, innerWidth: 1440, innerHeight: 900,
  });
  vm.runInContext(readFileSync(new URL('../assets/mockups.js', import.meta.url), 'utf8'), context);
  return context;
}

test('candidate settings open from the signed-in account identity', () => {
  const context = loadNavigation();
  for (const route of ['home', 'apps', 'profile']) {
    vm.runInContext("S.role='cand'; S.user={name:'Nguyễn Văn A'}", context);
    const nav = vm.runInContext(`navigation('${route}')`, context);
    assert.doesNotMatch(nav, /candidate-settings|Cài đặt|href="#(?:apps|profile)"/);
    const account = vm.runInContext(`accountControls('${route}')`, context);
    assert.match(account, /<summary[^>]*aria-label="Tài khoản của Nguyễn Văn A"/);
    assert.match(account, /Nguyễn Văn A/);
    assert.match(account, /Ứng viên/);
    assert.match(account, /href="#apps"/);
    assert.match(account, /href="#profile"/);
    assert.match(account, /id="lo"/);
    if (route !== 'home') assert.match(account, new RegExp(`href="#${route}" class="on" aria-current="page"`));
  }
});

test('signed-out users keep login links without account settings', () => {
  const context = loadNavigation();
  const html = vm.runInContext("S.user=null; accountControls('home')", context);
  assert.doesNotMatch(html, /candidate-settings/);
  assert.match(html, /Đăng nhập/);
  assert.match(html, /Đăng ký/);
});

test('employer and admin navigation keep their existing routes', () => {
  const context = loadNavigation();
  for (const [role, route] of [['emp', 'profile'], ['adm', 'users']]) {
    const html = vm.runInContext(`S.role='${role}'; S.user={}; navigation('${route}')`, context);
    assert.doesNotMatch(html, /candidate-settings/);
    assert.match(html, new RegExp(`href="#${route}" class="on" aria-current="page"`));
  }
});

test('candidate notification bell sits beside the account and tracks unread demo updates', () => {
  const context = loadNavigation();
  vm.runInContext("S.role='cand';S.user={name:'Nguyễn Văn A'};S.notificationRead={}",context);
  const before = vm.runInContext("accountControls('home')",context);
  assert.match(before, /class="notification-menu"/);
  assert.ok(before.indexOf('notification-menu') < before.indexOf('candidate-settings'));
  assert.match(before, /Thông báo, 1 chưa đọc/);
  assert.match(before, /Đang xem xét/);
  vm.runInContext("S.notificationRead[2]=true",context);
  const after=vm.runInContext("accountControls('home')",context);
  assert.match(after,/Thông báo, 0 chưa đọc/);
  assert.doesNotMatch(after,/class="notification-badge"/);
  vm.runInContext("S.user=null",context);
  assert.doesNotMatch(vm.runInContext("accountControls('home')",context),/notification-menu/);
});

test('notification drawer separates unread and read items and shows total unread',()=>{
 const context=loadNavigation();
 vm.runInContext("S.role='cand';S.user={name:'Nguyễn Văn A'};S.applied={0:'Đã nộp',2:'Đang xem xét'};S.notificationRead={0:true};S.notificationFilter='unread'",context);
 const unread=vm.runInContext('candidateNotificationBell()',context);
 assert.match(unread,/data-notification-filter="unread"[^>]*aria-pressed="true"/);
 assert.match(unread,/data-notification-filter="read"[^>]*aria-pressed="false"/);
 assert.match(unread,/notification-tab-count[^>]*>1</);
 assert.match(unread,/data-notification-id="2"/);assert.doesNotMatch(unread,/data-notification-id="0"/);
 vm.runInContext("S.notificationFilter='read'",context);
 const read=vm.runInContext('candidateNotificationBell()',context);
 assert.match(read,/data-notification-id="0"/);assert.doesNotMatch(read,/data-notification-id="2"/);
 assert.doesNotMatch(read,/notification-status/);
});
