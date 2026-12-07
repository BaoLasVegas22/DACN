import assert from 'node:assert/strict';
import test from 'node:test';
import {cvSchema,emptyCv,applyForJob,getResumes,saveResume,requestRecovery,getNotifications} from '../src/recruitment-api.js';
const json=data=>new Response(JSON.stringify(data),{status:200});
test('workspace APIs validate filters, keep pagination and enforce catalog input before requests',async t=>{
 const api=await import('../src/recruitment-api.js');const calls=[];
 t.mock.method(globalThis,'fetch',async(url,options)=>{calls.push([url,options]);return json(url==='/api/auth/csrf'?{token:'token',headerName:'X-CSRF-TOKEN'}:url.includes('/users?')?{items:[],total:0,totalPages:0,page:2,size:20}:{code:'new-category'});});
 await api.getAdminUsers({q:'Nguyễn & An',status:'ACTIVE',accountType:'candidate',page:2});
 assert.ok(calls[0][0].includes('q=Nguy%E1%BB%85n+%26+An'));assert.ok(calls[0][0].includes('page=2'));
 await assert.rejects(api.getAdminUsers({page:-1}));await assert.rejects(api.addCatalog('skill',' '));
 assert.equal(calls.length,1);
 await api.addCatalog('category',' Dịch vụ khách hàng ');
 assert.equal(JSON.parse(calls[2][1].body).name,'Dịch vụ khách hàng');assert.equal(calls[2][1].headers['X-CSRF-TOKEN'],'token');
});
test('workspace metrics reject malformed totals instead of displaying fake statistics',async t=>{
 const api=await import('../src/recruitment-api.js');t.mock.method(globalThis,'fetch',async()=>json({totals:{liveJobs:-1},monthly:[],recent:[]}));
 await assert.rejects(api.getEmployerDashboard(),error=>error.code==='INVALID_RESPONSE');
});
test('aggregate statistics CSV includes all months and no personal records',async()=>{
 const {statisticsCsv}=await import('../src/recruitment-api.js');
 const csv=statisticsCsv({monthly:[{month:'2026-11',applications:0},{month:'2026-12',applications:7}],totals:{users:2,liveJobs:1,applications:7,companies:1}});
 assert.ok(csv.startsWith('\uFEFF'));assert.ok(csv.includes('2026-11,0'));assert.ok(csv.includes('2026-12,7'));assert.ok(csv.includes('Người dùng,2'));
});
test('password change keeps meaningful spaces, rejects blank values and uses CSRF',async t=>{
 const api=await import('../src/recruitment-api.js');const calls=[];t.mock.method(globalThis,'fetch',async(url,options)=>{calls.push([url,options]);return json(url==='/api/auth/csrf'?{token:'token',headerName:'X-CSRF-TOKEN'}:{message:'Đã cập nhật'});});
 await assert.rejects(api.changePassword('','valid-password'));assert.equal(calls.length,0);
 await api.changePassword(' current-password ',' new-password ');
 assert.equal(calls[1][0],'/api/auth/change-password');assert.deepEqual(JSON.parse(calls[1][1].body),{currentPassword:' current-password ',password:' new-password '});assert.equal(calls[1][1].headers['X-CSRF-TOKEN'],'token');
});
test('CV schema validates contacts, ignores unknown fields and bounds content',()=>{
 const valid={...emptyCv,name:'Nguyễn Minh Anh',title:'Marketing',email:'anh@example.com'};
 assert.equal(cvSchema.parse({...valid,extra:'ignored'}).extra,undefined);
 assert.equal(cvSchema.safeParse({...valid,name:'  '}).success,false);
 assert.equal(cvSchema.safeParse({...valid,template:'<script>'}).success,false);
 assert.equal(cvSchema.safeParse({...valid,skills:'x'.repeat(2001)}).success,false);
});
test('invalid application data never sends a request',async t=>{
 const fetch=t.mock.method(globalThis,'fetch',async()=>{throw Error('unexpected');});
 await assert.rejects(applyForJob({jobId:1,fullName:' ',phone:'123'}));
 assert.equal(fetch.mock.callCount(),0);
});
test('private CV responses are validated and saving uses session CSRF',async t=>{
 const cv={...emptyCv,name:'Anh',title:'Kế toán',email:'anh@example.com'};
 const calls=[];t.mock.method(globalThis,'fetch',async(url,options)=>{calls.push([url,options]);return json(url==='/api/auth/csrf'?{token:'token',headerName:'X-CSRF-TOKEN'}:{...cv,id:1,hasPdf:false});});
 await saveResume(cv);
 assert.equal(calls[1][0],'/api/recruitment/resumes');
 assert.equal(calls[1][1].headers['X-CSRF-TOKEN'],'token');
 assert.equal(calls[1][1].credentials,'same-origin');
});
test('malformed CV lists do not become fake success or empty data',async t=>{
 t.mock.method(globalThis,'fetch',async()=>json([{id:'wrong'}]));
 await assert.rejects(getResumes(),error=>error.code==='INVALID_RESPONSE');
});

test('private list pagination preserves older records and rejects invalid page numbers',async t=>{
 const calls=[];t.mock.method(globalThis,'fetch',async url=>{calls.push(url);return json([]);});
 await getNotifications(1);
 assert.equal(calls[0],'/api/recruitment/notifications?page=1');
 await assert.rejects(getNotifications(-1));
 assert.equal(calls.length,1);
});

test('notification unread count is validated independently of the paginated list',async t=>{
 const api=await import('../src/recruitment-api.js');
 const fetch=t.mock.method(globalThis,'fetch',async()=>json({count:125}));
 assert.equal(await api.getNotificationUnreadCount(),125);
 assert.equal(fetch.mock.calls[0].arguments[0],'/api/recruitment/notifications/unread-count');
 fetch.mock.mockImplementation(async()=>json({count:-1}));
 await assert.rejects(api.getNotificationUnreadCount(),error=>error.code==='INVALID_RESPONSE');
});

test('notification read filters reach the server with pagination and reject invalid filters',async t=>{
 const calls=[];t.mock.method(globalThis,'fetch',async url=>{calls.push(url);return json([]);});
 await getNotifications(0,false);await getNotifications(1,true);
 assert.deepEqual(calls,['/api/recruitment/notifications?page=0&read=false','/api/recruitment/notifications?page=1&read=true']);
 await assert.rejects(getNotifications(0,'unread'));
 assert.equal(calls.length,2);
});

test('avatar upload rejects invalid files before a request and sends valid images with CSRF',async t=>{
 const api=await import('../src/recruitment-api.js');const calls=[];
 t.mock.method(globalThis,'fetch',async(url,options)=>{calls.push([url,options]);return json(url==='/api/auth/csrf'?{token:'token',headerName:'X-CSRF-TOKEN'}:{id:'candidate',fullName:'Anh',email:'anh@example.test',accountType:'candidate',moderator:false,title:'',phone:'',location:'',summary:'',skills:'',searchable:false,jobAlerts:false,alertCategory:'',alertLocation:'',alertKeyword:'',avatarUrl:'/api/recruitment/profile/avatar?v=1'});});
 await assert.rejects(api.uploadAvatar(new File(['<svg/>'],'avatar.svg',{type:'image/svg+xml'})));
 await assert.rejects(api.uploadAvatar(new File([new Uint8Array(2*1024*1024+1)],'avatar.png',{type:'image/png'})));
 assert.equal(calls.length,0);
 const result=await api.uploadAvatar(new File(['png contents'],'avatar.png',{type:'image/png'}));
 assert.equal(result.avatarUrl,'/api/recruitment/profile/avatar?v=1');assert.equal(calls[1][0],'/api/recruitment/profile/avatar');assert.equal(calls[1][1].headers['X-CSRF-TOKEN'],'token');assert.ok(calls[1][1].body instanceof FormData);assert.equal(calls[1][1].headers['Content-Type'],undefined);
});

test('candidate account deletion requires the current password and session CSRF',async t=>{
 const {deleteCandidateAccount}=await import('../src/recruitment-api.js');
 const calls=[];
 t.mock.method(globalThis,'fetch',async(url,options)=>{
   calls.push([url,options]);
   return json(url==='/api/auth/csrf'?{token:'csrf',headerName:'X-CSRF-TOKEN'}:{message:'Đã xóa tài khoản ứng viên.'});
 });
 await assert.rejects(deleteCandidateAccount('  '));
 assert.equal(calls.length,0);
 await deleteCandidateAccount(' password ');
 const [url,options]=calls[1];
 assert.equal(url,'/api/auth/candidate-account');
 assert.equal(options.method,'DELETE');
 assert.equal(options.headers['X-CSRF-TOKEN'],'csrf');
 assert.deepEqual(JSON.parse(options.body),{currentPassword:' password '});
});
