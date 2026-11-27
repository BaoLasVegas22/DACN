import assert from 'node:assert/strict';
import test from 'node:test';
import { QueryClient, MutationObserver } from '@tanstack/react-query';
import { loginMutationOptions } from '../src/login-mutation.js';

const payload = { email: 'a@example.com', password: 'password123', accountType: 'candidate' };

test('login tracks pending requests and clears credentials and response after reset', async () => {
  const client = new QueryClient();
  let resolveRequest;
  let received;
  const observer = new MutationObserver(client, loginMutationOptions(value => {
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

test('login does not retry rejected credentials automatically', async () => {
  const client = new QueryClient();
  let attempts = 0;
  const observer = new MutationObserver(client, loginMutationOptions(async () => {
    attempts += 1;
    throw new Error('Invalid credentials');
  }));
  await assert.rejects(observer.mutate(payload), /Invalid credentials/);
  assert.equal(attempts, 1);
  assert.equal(observer.getCurrentResult().isError, true);
  observer.reset();
  client.clear();
});

test('login cannot succeed without a configured service', async () => {
  await assert.rejects(loginMutationOptions().mutationFn(payload), /not configured/);
});
