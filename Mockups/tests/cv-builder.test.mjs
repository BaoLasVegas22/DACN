import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';

function loadBuilder() {
  const element = () => ({ style: {}, appendChild() {}, setAttribute() {}, addEventListener() {}, classList: { contains: () => false } });
  const context = vm.createContext({
    document: { addEventListener() {}, createElement: element, head: element(), body: element(), getElementById: () => null },
    addEventListener() {}, setTimeout() {}, innerWidth: 1440, innerHeight: 900,
  });
  vm.runInContext(readFileSync(new URL('../assets/mockups.js', import.meta.url), 'utf8'), context);
  return context;
}

test('CV drafts accept known fields and templates with bounded text', () => {
  const context = loadBuilder();
  const draft = JSON.parse(vm.runInContext(`JSON.stringify(cvDraft({template:'unknown',name:42,summary:'a'.repeat(5000),extra:'ignored'}))`, context));
  assert.equal(draft.template, 'modern');
  assert.equal(draft.name, '');
  assert.equal(draft.summary.length, 2000);
  assert.equal(Object.hasOwn(draft, 'extra'), false);
  assert.equal(vm.runInContext('cvDraft(null).template', context), 'modern');
});

test('all CV templates render entered text safely and omit empty optional sections when created', () => {
  const context = loadBuilder();
  for (const template of ['professional', 'modern', 'minimal']) {
    const html = vm.runInContext(`cvPreview({template:'${template}',name:'<img src=x onerror=alert(1)>',title:'Lập trình viên',email:'ban@example.com',experience:'Dòng 1\\nDòng 2'}, true)`, context);
    assert.match(html, new RegExp(`cv-sheet ${template}`));
    assert.match(html, /&lt;img src=x onerror=alert\(1\)&gt;/);
    assert.doesNotMatch(html, /<img/);
    assert.match(html, /Dòng 1\nDòng 2/);
    assert.match(html, /Kinh nghiệm làm việc/);
    assert.doesNotMatch(html, /Mục tiêu nghề nghiệp|Học vấn|Kỹ năng|cv-example/);
  }
});

test('CV editor offers three templates, labeled fields and native required input validation', () => {
  const context = loadBuilder();
  const html = vm.runInContext('V.cv()', context);
  assert.equal((html.match(/type="radio"/g) || []).length, 3);
  assert.match(html, /id="cv-name"[^>]*required/);
  assert.match(html, /id="cv-email"[^>]*type="email"[^>]*required/);
  assert.match(html, /id="cv-title"[^>]*required/);
  assert.match(html, /data-cv-print[^>]*disabled/);
  assert.match(html, /role="status"/);
  assert.doesNotMatch(html, /novalidate|Trang chủ/);
});
