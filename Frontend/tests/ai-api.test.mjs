import assert from 'node:assert/strict';
import test from 'node:test';
const json=data=>new Response(JSON.stringify(data),{status:200});
test('AI requests require explicit consent and bounded unique owned-record selections',async t=>{
 const api=await import('../src/ai-api.js');const fetch=t.mock.method(globalThis,'fetch',async()=>{throw Error('unexpected request');});
 await assert.rejects(api.recommendJobs({consent:false}));await assert.rejects(api.screenResumes({consent:true,jobId:1,applicationIds:[1,1]}));await assert.rejects(api.screenResumes({consent:true,jobId:1,applicationIds:[1,2,3,4,5,6]}));await assert.rejects(api.askAssistant({consent:true,message:' '}));assert.equal(fetch.mock.callCount(),0);
});
test('AI readiness stays unavailable until backend configuration is ready',async t=>{
 const {getAiStatus}=await import('../src/ai-api.js');t.mock.method(globalThis,'fetch',async()=>json({available:false,reason:'Chưa cấu hình ngân sách',provider:'DeepSeek',model:'deepseek-flash',enabled:true,skillWeight:60,displayThreshold:0,dailyLimit:10,remainingRequests:10}));
 const state=await getAiStatus();assert.equal(state.available,false);assert.equal(state.reason,'Chưa cấu hình ngân sách');
});
test('AI admin settings use CSRF and never send model credentials from the browser',async t=>{
 const {updateAiSettings}=await import('../src/ai-api.js');const calls=[];
 const status={available:false,reason:'Chưa cấu hình',provider:'DeepSeek',model:'deepseek-flash',enabled:true,skillWeight:60,displayThreshold:0,dailyLimit:10,serverEnabled:false,keyConfigured:false,monthlyBudgetUsd:0,period:'2026-12',committedUsd:0,requests:0,failed:0,pending:0,chargedUsd:0,promptTokens:0,completionTokens:0};
 t.mock.method(globalThis,'fetch',async(url,options)=>{calls.push([url,options]);return json(url==='/api/auth/csrf'?{token:'test-csrf',headerName:'X-CSRF-TOKEN'}:status);});
 await updateAiSettings({enabled:true,skillWeight:60,displayThreshold:0,apiKey:'must-not-send'});
 assert.equal(calls[1][0],'/api/recruitment/admin/ai');assert.equal(calls[1][1].method,'PUT');assert.equal(calls[1][1].headers['X-CSRF-TOKEN'],'test-csrf');assert.equal(JSON.parse(calls[1][1].body).apiKey,undefined);
});
test('malformed model results never become rendered successful AI content',async t=>{
 const {askAssistant}=await import('../src/ai-api.js');t.mock.method(globalThis,'fetch',async url=>json(url==='/api/auth/csrf'?{token:'test-csrf',headerName:'X-CSRF-TOKEN'}:{runId:'bad-id',model:'deepseek-flash',createdAt:'today',data:{answer:'Invented',jobs:[{id:'javascript:alert(1)'}]}}));
 await assert.rejects(askAssistant({consent:true,message:'Tìm việc'}),error=>error.code==='INVALID_RESPONSE');
});

test('JobBot chats with the default candidate profile after consent and sends prior turns', async t => {
  const {askAssistant} = await import('../src/ai-api.js');
  const calls = [];
  const response = {runId:'269f960e-b313-477d-8c03-3b2f8f4b2099',model:'deepseek-flash',createdAt:'2026-12-05T00:00:00Z',data:{answer:'Hãy chuẩn bị ví dụ từ công việc gần đây.',jobs:[]}};
  t.mock.method(globalThis,'fetch',async (url,options)=>{
    calls.push({url,options});
    return json(url === '/api/auth/csrf' ? {token:'csrf',headerName:'X-CSRF-TOKEN'} : response);
  });
  const question = {consent:true,message:'Tôi nên chuẩn bị gì?',history:[{role:'user',text:'Tôi muốn tìm việc.'}]};
  await assert.rejects(askAssistant({...question,consent:false}));
  assert.equal(calls.length,0);
  assert.deepEqual(await askAssistant(question),response);
  assert.equal(calls[1].url,'/api/recruitment/ai/chat');
  assert.deepEqual(JSON.parse(calls[1].options.body),question);
});
