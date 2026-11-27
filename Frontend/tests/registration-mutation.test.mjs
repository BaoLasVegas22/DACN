import assert from 'node:assert/strict';
import test from 'node:test';
import { QueryClient, MutationObserver } from '@tanstack/react-query';
import { registrationMutationOptions } from '../src/registration-mutation.js';

const payload = {
  fullName: 'Nguyễn Văn A', email: 'a@example.com', password: 'password123', accountType: 'candidate',
};

test('TanStack mutation tracks pending state and discards the backend response', async () => {
  const client = new QueryClient();
  let resolveRequest;
  let received;
  const observer = new MutationObserver(client, registrationMutationOptions(value => {
    received = value;
    return new Promise(resolve => { resolveRequest = resolve; });
  }));
  const unsubscribe = observer.subscribe(() => {});
  const request = observer.mutate(payload);
  await new Promise(resolve => setImmediate(resolve));
  assert.equal(observer.getCurrentResult().isPending, true);
  assert.deepEqual(received, payload);
  resolveRequest({ token: 'must-not-be-cached' });
  assert.equal(await request, null);
  assert.equal(observer.getCurrentResult().data, null);
  observer.reset();
  unsubscribe();
  await new Promise(resolve => setTimeout(resolve, 15));
  assert.equal(client.getMutationCache().getAll().length, 0);
  client.clear();
});

test('failed registration is not retried automatically', async () => {
  const client = new QueryClient();
  let attempts = 0;
  const observer = new MutationObserver(client, registrationMutationOptions(async () => {
    attempts += 1;
    throw new Error('Service unavailable');
  }));
  await assert.rejects(observer.mutate(payload), /Service unavailable/);
  assert.equal(attempts, 1);
  assert.equal(observer.getCurrentResult().isError, true);
  observer.reset();
  client.clear();
});

test('an unconfigured registration service cannot report success', async () => {
  const options = registrationMutationOptions();
  await assert.rejects(options.mutationFn(payload), /not configured/);
});
