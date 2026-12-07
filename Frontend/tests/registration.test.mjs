import assert from 'node:assert/strict';
import test from 'node:test';
import { accountTypeSchema, createRegistrationPayload, registrationSchema, validateRegistration } from '../src/registration.js';

const valid = {
  fullName: 'Nguyễn Thị Minh Anh',
  email: 'minhanh@example.com',
  password: 'matkhau123',
  confirmPassword: 'matkhau123',
};

test('reports every missing required field', () => {
  const errors = validateRegistration({ fullName: '  ', email: '', password: '', confirmPassword: '' });
  assert.deepEqual(Object.keys(errors), ['fullName', 'email', 'password', 'confirmPassword']);
});

test('accepts Vietnamese names and surrounding whitespace in email', () => {
  assert.deepEqual(validateRegistration({ ...valid, email: '  minhanh@example.com  ' }), {});
});

test('rejects malformed email addresses, including embedded whitespace', () => {
  for (const email of ['khong-co-email', 'ban@', 'ban@vidu', 'ban @example.com', 'ban@example .com', 'ban@@example.com']) {
    assert.ok(validateRegistration({ ...valid, email }).email, email);
  }
});

test('retains the mockup minimum of six password characters', () => {
  assert.ok(validateRegistration({ ...valid, password: '12345', confirmPassword: '12345' }).password);
  assert.deepEqual(validateRegistration({ ...valid, password: '123456', confirmPassword: '123456' }), {});
});

test('requires matching passwords without silently trimming them', () => {
  assert.ok(validateRegistration({ ...valid, confirmPassword: 'matkhau123 ' }).confirmPassword);
  const fields = { ...valid, password: ' password ', confirmPassword: ' password ' };
  assert.deepEqual(validateRegistration(fields), {});
  assert.equal(createRegistrationPayload(fields, 'candidate').password, ' password ');
});

test('trims identity fields and excludes password confirmation from the payload', () => {
  const payload = createRegistrationPayload({ ...valid, fullName: '  Nguyễn Thị Minh Anh  ', email: ' minhanh@example.com ' }, 'candidate');
  assert.deepEqual(payload, {
    fullName: valid.fullName, email: valid.email, password: valid.password, accountType: 'candidate',
  });
  assert.equal('confirmPassword' in payload, false);
});

test('preserves the selected employer role in the integration payload', () => {
  const company = {companyName:'Công ty thử nghiệm',registrationNumber:'0123456789',companyAddress:'12 Nguyễn Huệ'};
  assert.deepEqual(Object.keys(validateRegistration({...valid,companyName:'',registrationNumber:'',companyAddress:''},'employer')),Object.keys(company));
  assert.throws(()=>createRegistrationPayload(valid,'employer'));
  assert.equal(createRegistrationPayload({...valid,...company},'employer').registrationNumber,company.registrationNumber);
  assert.equal(createRegistrationPayload({...valid,...company},'candidate').companyName,undefined);
});

test('Zod rejects unexpected data types rather than coercing them', () => {
  assert.equal(registrationSchema.safeParse({ ...valid, password: 123456 }).success, false);
  assert.equal(registrationSchema.safeParse({ ...valid, email: null }).success, false);
});

test('only the two public registration roles are accepted', () => {
  assert.equal(accountTypeSchema.safeParse('admin').success, false);
  assert.throws(() => createRegistrationPayload(valid, 'admin'));
});

test('payload creation cannot bypass password confirmation validation', () => {
  assert.throws(() => createRegistrationPayload({ ...valid, confirmPassword: 'different' }, 'candidate'));
});

test('unknown fields are excluded from the registration payload', () => {
  const payload = createRegistrationPayload({ ...valid, isAdmin: true, token: 'untrusted' }, 'candidate');
  assert.deepEqual(Object.keys(payload), ['fullName', 'email', 'password', 'accountType']);
});
