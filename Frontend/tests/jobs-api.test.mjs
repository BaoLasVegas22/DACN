import assert from 'node:assert/strict';
import test from 'node:test';
import { formatSalary, getHome, getJobs, getJob, getSavedJobIds, getJobFilters, jobSearchParams, jobSearchHref, readJobSearch, setJobSaved } from '../src/jobs-api.js';

const json = (data, status = 200) => new Response(JSON.stringify(data), { status });
const company = { id: 1, name: 'Công ty kiểm thử', logoText: 'CT' };
const job = { id: 1, title: 'Java Developer', company, location: 'Hà Nội', employmentType: 'Toàn thời gian',
  salaryMin: 10000000, salaryMax: 20000000, experienceYears: 2, skills: ['Java'], createdAt: '2026-11-27T00:00:00Z', expiresAt: null };

test('empty home data preserves zero counts and never substitutes demo jobs', async t => {
  const data = { stats: { jobCount: 0, companyCount: 0 }, companies: [], featuredJobs: [], categories: [], locations: [] };
  const mocked = t.mock.method(globalThis, 'fetch', async () => json(data));
  assert.deepEqual(await getHome(), data);
  assert.equal(mocked.mock.calls[0].arguments[0], '/api/home');
});

test('search encodes Vietnamese text and normalizes filters with bounded pagination', () => {
  const params = jobSearchParams({ q: ' Java & React ', location: ' Hà Nội ', company: 4, page: 2, size: 6 });
  assert.equal(params.get('q'), 'Java & React');
  assert.equal(params.get('location'), 'Hà Nội');
  assert.equal(params.get('company'), '4');
  assert.equal(params.get('page'), '2');
  assert.equal(jobSearchParams().get('q'), '');
});

test('invalid search filters are rejected before any request', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => { throw new Error('Unexpected request'); });
  for (const values of [{ page: -1 }, { size: 100 }, { q: 'a'.repeat(201) }, { company: 0 }, { page: NaN }, { experience: 'expert' }, { sort: 'salary_min' }]) {
    await assert.rejects(getJobs(values), error => error.code === 'INVALID_PARAMETERS');
  }
  assert.equal(mocked.mock.callCount(), 0);
});

test('job search URLs preserve filters and link to the dedicated page', () => {
  const input = { q: 'Java', location: 'Hà Nội', company: 5, experience: 'senior', sort: 'salary', page: 2 };
  const href = new URL(jobSearchHref(input), 'http://localhost');
  assert.equal(href.pathname, '/tim-viec-lam');
  assert.equal(href.searchParams.get('experience'), 'senior');
  assert.equal(href.searchParams.get('sort'), 'salary');
  assert.deepEqual(readJobSearch(Object.fromEntries(href.searchParams)), { ...input, size: 6 });
  assert.equal(jobSearchParams().has('experience'), false);
  assert.equal(jobSearchParams().has('sort'), false);
});

test('filter options come from the public API and preserve an empty catalog', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => json({ locations: [], skills: [] }));
  assert.deepEqual(await getJobFilters(), { locations: [], skills: [] });
  assert.equal(mocked.mock.calls[0].arguments[0], '/api/jobs/filters');
  mocked.mock.mockImplementation(async () => json({ locations: ['Hà Nội'], skills: ['Java', 'Docker'] }));
  assert.deepEqual(await getJobFilters(), { locations: ['Hà Nội'], skills: ['Java', 'Docker'] });
});

test('malformed filter metadata is rejected rather than replaced with mockup values', async t => {
  t.mock.method(globalThis, 'fetch', async () => json({ locations: [42], skills: [] }));
  await assert.rejects(getJobFilters(), error => error.code === 'INVALID_RESPONSE');
});

test('search reads API pagination and sends only query parameters', async t => {
  const data = { items: [job], totalElements: 7, totalPages: 2, page: 0, size: 6 };
  const mocked = t.mock.method(globalThis, 'fetch', async () => json(data));
  assert.deepEqual(await getJobs({ q: 'Java' }), data);
  const [url, options] = mocked.mock.calls[0].arguments;
  assert.equal(new URL(url, 'http://localhost').searchParams.get('q'), 'Java');
  assert.equal(options.credentials, 'same-origin');
  assert.equal(options.cache, 'no-store');
  assert.equal(options.body, undefined);
});

test('malformed home and job responses produce safe errors', async t => {
  t.mock.method(globalThis, 'fetch', async () => json({ internal: 'details' }));
  await assert.rejects(getHome(), error => error.code === 'INVALID_RESPONSE' && !error.message.includes('internal'));
  await assert.rejects(getJobs(), error => error.code === 'INVALID_RESPONSE');
});

test('job details are validated and unavailable-job errors are preserved', async t => {
  const data = { job, description: 'Mô tả', requirements: 'Java', benefits: 'Đào tạo' };
  const mocked = t.mock.method(globalThis, 'fetch', async () => json(data));
  assert.deepEqual(await getJob(1), data);
  assert.equal(mocked.mock.calls[0].arguments[0], '/api/jobs/1');
  mocked.mock.mockImplementation(async () => json({ code: 'JOB_NOT_FOUND', message: 'Không còn tuyển.' }, 404));
  await assert.rejects(getJob(1), error => error.code === 'JOB_NOT_FOUND');
});

test('invalid job identifiers cannot be interpolated into an API route', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => { throw new Error('Unexpected request'); });
  for (const id of ['1/../../auth/logout', -1, 0, Number.MAX_SAFE_INTEGER + 1]) await assert.rejects(getJob(id));
  assert.equal(mocked.mock.callCount(), 0);
});

test('saved job IDs come from the authenticated API', async t => {
  const mocked = t.mock.method(globalThis, 'fetch', async () => json([1, 2]));
  assert.deepEqual(await getSavedJobIds(), [1, 2]);
  assert.equal(mocked.mock.calls[0].arguments[0], '/api/jobs/saved');
});

test('save and unsave fetch fresh CSRF and use PUT or DELETE with cookies', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push({ url, options });
    return url.endsWith('/csrf') ? json({ token: 'fresh-token', headerName: 'X-CSRF-TOKEN' }) : json({ message: 'Đã cập nhật.' });
  });
  await setJobSaved(1, true);
  await setJobSaved(1, false);
  for (const index of [1, 3]) {
    assert.equal(calls[index].url, '/api/jobs/1/saved');
    assert.equal(calls[index].options.headers['X-CSRF-TOKEN'], 'fresh-token');
    assert.equal(calls[index].options.credentials, 'same-origin');
  }
  assert.equal(calls[1].options.method, 'PUT');
  assert.equal(calls[3].options.method, 'DELETE');
});

test('failed saves reject without reporting success', async t => {
  t.mock.method(globalThis, 'fetch', async url => url.endsWith('/csrf') ? json({ token: 'csrf', headerName: 'X-CSRF-TOKEN' })
    : json({ code: 'ACCESS_DENIED', message: 'Không đủ quyền.' }, 403));
  await assert.rejects(setJobSaved(1, true), error => error.code === 'ACCESS_DENIED');
});

test('salary formatting supports negotiated salaries, zero, exact and open ranges', () => {
  assert.equal(formatSalary(null, null), 'Thỏa thuận');
  assert.equal(formatSalary(0, 0), '0 triệu');
  assert.equal(formatSalary(10000000, 20000000), '10–20 triệu');
  assert.equal(formatSalary(15000000, 15000000), '15 triệu');
  assert.equal(formatSalary(15000000, null), 'Từ 15 triệu');
  assert.equal(formatSalary(null, 20000000), 'Đến 20 triệu');
});


test('multi-industry filters preserve URLs and reject reversed salary ranges',()=>{
 const input={category:'marketing',level:'staff',workMode:'hybrid',employmentType:'Toàn thời gian',salaryMin:10000000,salaryMax:20000000};
 const href=new URL(jobSearchHref(input),'http://localhost');
 for(const [key,value] of Object.entries(input))assert.equal(href.searchParams.get(key),String(value));
 const restored=readJobSearch(Object.fromEntries(href.searchParams));
 for(const [key,value] of Object.entries(input))assert.equal(restored[key],value);
 assert.throws(()=>jobSearchParams({...input,salaryMin:30000000}),error=>error.code==='INVALID_PARAMETERS');
 assert.throws(()=>jobSearchParams({workMode:'invented'}),error=>error.code==='INVALID_PARAMETERS');
});
