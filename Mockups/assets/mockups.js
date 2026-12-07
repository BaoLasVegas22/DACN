/* JobConnect demo state, recruitment portal views and local interactions. No backend calls. */
const NAV={cand:[['home','Khám phá việc làm'],['jobs','Việc làm'],['cv','Tạo CV'],['apps','Đơn ứng tuyển & lịch phỏng vấn'],['profile','Hồ sơ']],emp:[['dash','Tổng quan'],['screen','So khớp CV mẫu'],['interview','Lịch phỏng vấn'],['post','Đăng tin'],['profile','Công ty']],adm:[['users','Người dùng'],['moderate','Kiểm duyệt'],['catalog','Danh mục'],['reports','Báo cáo'],['aicfg','Cấu hình demo'],['logs','Nhật ký']]};
const J=[{t:'Senior Java Backend Developer',c:'FPT Software',l:'Hà Nội',s:'30–45 triệu',k:['Java','Spring Boot','PostgreSQL','Docker'],y:3},
{t:'Java Microservices Engineer',c:'VNG Corp',l:'TP.HCM',s:'28–40 triệu',k:['Java','Microservices','Kafka','AWS'],y:4},
{t:'Fullstack Developer (React/Java)',c:'MoMo',l:'TP.HCM',s:'22–35 triệu',k:['React','Java','Spring Boot'],y:2},
{t:'Backend Developer (Spring Boot)',c:'Tiki',l:'Hà Nội',s:'20–32 triệu',k:['Java','Spring Boot','Liquibase','PostgreSQL'],y:2},
{t:'DevOps Engineer',c:'Viettel',l:'Hà Nội',s:'25–38 triệu',k:['Docker','AWS','Kafka'],y:3},
{t:'Junior Java Developer',c:'VinAI',l:'Đà Nẵng',s:'12–18 triệu',k:['Java','Spring Boot','PostgreSQL'],y:1},
{t:'Nhân viên Kinh doanh',c:'Doanh nghiệp mẫu A',l:'TP.HCM',s:'10–18 triệu',k:['Kinh doanh','Giao tiếp','CRM'],y:0},
{t:'Chuyên viên Marketing',c:'Doanh nghiệp mẫu B',l:'Hà Nội',s:'12–20 triệu',k:['Marketing','Nội dung','Phân tích dữ liệu'],y:1},
{t:'Kế toán Tổng hợp',c:'Doanh nghiệp mẫu C',l:'Đà Nẵng',s:'12–16 triệu',k:['Kế toán','Excel','Báo cáo'],y:2},
{t:'Nhân viên Bán hàng',c:'Cửa hàng mẫu D',l:'TP.HCM',s:'7–10 triệu',k:['Bán hàng','Giao tiếp'],y:0}];
const POOL=['Java','Spring Boot','PostgreSQL','Docker','Microservices','AWS','Kafka','React','Liquibase'];
const C=[{n:'Nguyễn Minh Anh',t:'Senior Backend Engineer',y:5,k:['Java','Spring Boot','PostgreSQL','Docker','Kafka','Microservices'],e:'ĐH Bách khoa HN',x:'Dẫn dắt nhóm 5 người, tối ưu hệ thống thanh toán 2 triệu giao dịch/ngày.'},
{n:'Trần Quốc Bảo',t:'Java Developer',y:4,k:['Java','Spring Boot','PostgreSQL','AWS','Liquibase'],e:'ĐH FPT',x:'Triển khai CI/CD và migration cơ sở dữ liệu cho hệ thống ERP.'},
{n:'Lê Thu Hà',t:'Backend Developer',y:3,k:['Java','Spring Boot','Docker','React'],e:'ĐH Công nghệ',x:'Xây dựng API cho ứng dụng thương mại điện tử, có kinh nghiệm React.'},
{n:'Phạm Đức Long',t:'Software Engineer',y:2,k:['Java','PostgreSQL','Docker'],e:'ĐH Khoa học Tự nhiên',x:'Phát triển module báo cáo, đang học Spring Boot.'},
{n:'Vũ Khánh Linh',t:'Tech Lead',y:7,k:['Java','Spring Boot','Microservices','Kafka','AWS','Docker','PostgreSQL'],e:'ĐH Bách khoa TP.HCM',x:'Thiết kế kiến trúc microservices, mentor nhiều kỹ sư trẻ.'},
{n:'Hoàng Gia Huy',t:'Frontend Developer',y:3,k:['React','Docker'],e:'ĐH Sư phạm Kỹ thuật',x:'Chuyên giao diện React, ít kinh nghiệm backend.'},
{n:'Đặng Mỹ Linh',t:'Junior Developer',y:1,k:['Java','Spring Boot'],e:'ĐH Công nghiệp',x:'Mới tốt nghiệp, có 2 dự án Spring Boot cá nhân.'},
{n:'Bùi Tuấn Kiệt',t:'DevOps Engineer',y:5,k:['Docker','AWS','Kafka','PostgreSQL'],e:'ĐH Bách khoa HN',x:'Vận hành hạ tầng cloud, tự động hoá triển khai.'}];
const RES=[{n:'Ngô Thanh Tâm',t:'Java Developer',y:4,k:['Java','Spring Boot','PostgreSQL','Liquibase','Docker'],e:'ĐH FPT',x:'CV vừa tải lên: nhiều năm làm hệ thống quản lý nhân sự.'},{n:'Đỗ Hải Nam',t:'Backend Engineer',y:6,k:['Java','Kafka','AWS','Microservices'],e:'ĐH Bách khoa HN',x:'CV vừa tải lên: kinh nghiệm hệ thống tài chính phân tán.'},{n:'Lý Bảo Châu',t:'Fullstack Developer',y:2,k:['React','Java','Spring Boot'],e:'ĐH RMIT',x:'CV vừa tải lên: từng làm sản phẩm SaaS quy mô nhỏ.'}];
const S={role:'cand',q:'',loc:'',saved:{},applied:{2:'Đang xem xét'},cr:{job:0,sk:['Java','Spring Boot','PostgreSQL','Docker'],y:3,w:60,th:0},ran:false,run:false,open:-1,st:{},chat:[{u:0,t:'Xin chào! Sau khi chấm điểm, hãy hỏi mình: “top 3”, “ai thiếu Docker”, “tóm tắt”.'}]};
const $=i=>document.getElementById(i),pal=['#25765b','#39768b','#9b536c','#a77736','#557b41','#665b8c'];
const ini=n=>n.split(' ').slice(-2).map(x=>x[0]).join(''),col=n=>pal[[...n].reduce((a,c)=>a+c.charCodeAt(0),0)%pal.length];
const av=(n,s)=>`<div class="av" style="background:${col(n)};${s||''}">${escapeHTML(ini(n))}</div>`;
const tags=a=>a.map(x=>`<span class="tag">${escapeHTML(x)}</span>`).join('');
function score(c){const m=S.cr.sk.filter(x=>c.k.includes(x)),sk=S.cr.sk.length?m.length/S.cr.sk.length:1,ex=Math.min(1,c.y/Math.max(1,S.cr.y)),w=S.cr.w/100;return{m,miss:S.cr.sk.filter(x=>!c.k.includes(x)),v:Math.round(100*(w*sk+(1-w)*ex))}}
const verdict=v=>v>=80?['Rất phù hợp','ok']:v>=60?['Phù hợp','']:v>=40?['Cân nhắc','wa']:['Chưa phù hợp','er'];
const results=()=>C.map((c,i)=>({c,i,...score(c)})).filter(r=>r.v>=S.cr.th).sort((a,b)=>b.v-a.v);
// Shared visual primitives for the recruitment portal.
const escapeHTML = value => String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
function icon(name, size = 20) {
 const paths = {
  bell:'<path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4"/>',
  close:'<path d="m6 6 12 12M18 6 6 18"/>',
  search:'<circle cx="10.8" cy="10.8" r="6.8"/><path d="m16 16 4.5 4.5"/>',
  pin:'<path d="M20 10c0 6-8 12-8 12S4 16 4 10a8 8 0 1 1 16 0Z"/><circle cx="12" cy="10" r="2.5"/>',
  bag:'<rect x="3" y="7" width="18" height="14" rx="3"/><path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M3 12a21 21 0 0 0 18 0M10 12h4"/>',
  grid:'<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  user:'<circle cx="12" cy="8" r="4"/><path d="M4 21v-2a8 8 0 0 1 16 0v2"/>',
  people:'<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M22 21v-2a4 4 0 0 0-3-3.87"/><circle cx="9" cy="7" r="4"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
  spark:'<path d="m12 3 2.8 6.2L21 12l-6.2 2.8L12 21l-2.8-6.2L3 12l6.2-2.8ZM20 2v4M18 4h4"/>',
  calendar:'<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 11h18M8 15h2M14 15h2"/>',
  file:'<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8ZM14 2v6h6M8 13h8M8 17h5"/>',
  building:'<rect x="4" y="3" width="16" height="19" rx="2"/><path d="M9 22v-4h6v4M8 7h1M15 7h1M8 11h1M15 11h1M8 15h1M15 15h1"/>',
  shield:'<path d="m12 2 9 4v6c0 5-9 10-9 10S3 17 3 12V6ZM8 12l3 3 5-6"/>',
  visibility:'<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
  mail:'<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m4 7 8 6 8-6"/>',
  lock:'<rect x="5" y="10" width="14" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3m-4 5v2"/>',
  chart:'<path d="M3 3v18h18M7 16v-4M12 16V7M17 16v-7"/>',
  settings:'<path d="M4 6h16M4 12h16M4 18h16"/><circle cx="8" cy="6" r="2" fill="currentColor"/><circle cx="16" cy="12" r="2" fill="currentColor"/><circle cx="10" cy="18" r="2" fill="currentColor"/>',
  clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  bookmark:'<path d="M6 3h12v18l-6-4-6 4Z"/>',
  check:'<path d="m5 12 4 4L19 6"/>',
  plus:'<path d="M12 5v14M5 12h14"/>',
  code:'<path d="m7 7-5 5 5 5M17 7l5 5-5 5M14 3l-4 18"/>',
  headset:'<path d="M4 14v-3a8 8 0 0 1 16 0v3M4 12H2v6h4v-6ZM20 12h2v6h-4v-6ZM20 18v2h-6"/>',
  wallet:'<rect x="3" y="5" width="18" height="15" rx="3"/><path d="M3 8V5l14-3v3M21 10h-6v5h6"/>',
  chevron:'<path d="m9 5 7 7-7 7"/>',
  heart:'<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z"/>'
 };
 return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] || paths.bag}</svg>`;
}
const navIcons = {home:'grid',jobs:'bag',cv:'file',apps:'file',profile:'user',ai:'spark',dash:'grid',screen:'spark',interview:'calendar',post:'plus',users:'people',moderate:'shield',catalog:'grid',reports:'chart',aicfg:'settings',logs:'clock'};
function navigation(current) {
 const items = S.user ? NAV[S.role] : [['jobs','Tìm việc làm'],['cv','Tạo CV'],['profile','Hồ sơ & CV'],['ai','Gợi ý việc làm']];
 const link = ([route, label]) => `<a href="#${route}" class="${route === current ? 'on' : ''}"${route === current ? ' aria-current="page"' : ''}>${icon(navIcons[route])}<span>${label.replace('✨ ', '').replace('🤖 ', '')}</span></a>`;
 return items.filter(([route]) => route !== 'home' && (S.role !== 'cand' || !['apps', 'profile'].includes(route))).map(link).join('');
}
function candidateNotificationBell() {
 const all=Object.entries(S.applied).map(([id,status])=>({id,message:`Đơn ứng tuyển ${J[id]?.t||'của bạn'}: ${status}`,isRead:!!S.notificationRead?.[id]}));
 const unread=all.filter(row=>!row.isRead).length;
 const read=S.notificationFilter==='read';
 const rows=all.filter(row=>row.isRead===read);
 return `<details class="notification-menu" name="candidate-account"><summary class="notification-trigger" aria-label="Thông báo, ${unread} chưa đọc">${icon('bell',22)}${unread?`<span class="notification-badge" aria-hidden="true">${unread>99?'99+':unread}</span>`:''}</summary><section class="notification-panel" aria-label="Danh sách thông báo"><div class="notification-heading"><h2>Thông báo</h2><button type="button" data-notification-close aria-label="Đóng thông báo">${icon('close')}</button></div><div class="notification-tabs" role="group" aria-label="Trạng thái thông báo"><button type="button" data-notification-filter="unread" aria-pressed="${!read}">Chưa đọc <span class="notification-tab-count">${unread}</span></button><button type="button" data-notification-filter="read" aria-pressed="${read}">Đã đọc</button></div><div class="notification-body">${rows.length?`<ul class="notification-list">${rows.map(row=>`<li class="${row.isRead?'':'is-unread'}"><a href="#apps" data-notification-id="${escapeHTML(row.id)}"><span class="notification-message">${row.isRead?'':'<span class="notification-dot" aria-hidden="true"></span>'}${escapeHTML(row.message)}</span></a></li>`).join('')}</ul>`:`<div class="notification-empty"><h3>${read?'Chưa có thông báo đã đọc':'Không có thông báo chưa đọc'}</h3><p>Dữ liệu minh họa trong giao diện demo.</p></div>`}</div></section></details>`;
}

function accountControls(current) {
 if (!S.user) return `<a class="btn o s" href="#login" data-am="login">Đăng nhập</a><a class="btn s" href="#login" data-am="reg">Đăng ký</a>`;
 const identity = `<span class="av" style="background:${col(S.user.name)};width:32px;height:32px;font-size:12px;border-radius:50%">${escapeHTML(ini(S.user.name))}</span><span class="account-identity"><b>${escapeHTML(S.user.name)}</b><span class="mu">${ROLE[S.role]}</span></span>`;
 const logout = '<button class="btn o s" id="lo">Đăng xuất</button>';
 if (S.role !== 'cand') return `<div class="row" style="gap:8px">${identity}</div>` + logout;
 return candidateNotificationBell()+`<details class="candidate-settings" name="candidate-account"><summary aria-label="Tài khoản của ${escapeHTML(S.user.name)}">${identity}${icon('chevron', 14)}</summary><div class="settings-links"><p>Tài khoản của tôi</p>${[['apps','Đơn ứng tuyển & lịch phỏng vấn'],['profile','Hồ sơ']].map(([route,label]) => `<a href="#${route}" class="${route === current ? 'on' : ''}"${route === current ? ' aria-current="page"' : ''}>${icon(navIcons[route])}<span>${label}</span></a>`).join('')}</div></details>` + logout;
}
const brandMark = () => `<span class="brand-symbol">${icon('bag',23)}</span><span>Job<span class="brand-accent">Connect</span></span>`;
function companyLogo(name) {
 const marks={'FPT Software':['FPT','fpt'],'VNG Corp':['VNG','vng'],'MoMo':['momo','momo'],'Tiki':['tiki','tiki'],'Viettel':['viettel','viettel'],'VinAI':['VinAI','vinai']};
 const [label,style]=marks[name] || [ini(name),'generic'];
 return `<div class="company-logo ${style}" aria-label="${escapeHTML(name)}">${escapeHTML(label)}</div>`;
}
const pageHeading = (title,sub,kicker='KHÔNG GIAN LÀM VIỆC',action='') => `<div class="page-heading"><div><span class="eyebrow">${kicker}</span><h1>${title}</h1><p class="mu">${sub}</p></div>${action}</div>`;
const sectionHeading = (title,sub,link='') => `<div class="section-heading"><div><h2>${title}</h2>${sub?`<p class="mu">${sub}</p>`:''}</div>${link}</div>`;
const metric = (label,value,glyph,sub='') => `<div class="card metric"><span class="metric-icon">${icon(glyph)}</span><span class="mu">${label}</span><b>${value}</b>${sub?`<small>${sub}</small>`:''}</div>`;
function heroArt() {
 return `<aside class="hero-opportunities" aria-label="Một số vị trí đang tuyển"><div class="opportunity-heading"><span class="feature-icon">${icon('bag',23)}</span><div><b>Cơ hội tiếp theo của bạn</b><span>Khám phá các vị trí đang tuyển</span></div></div>${J.slice(0,2).map((j,i)=>`<a class="opportunity-row" href="#job-${i}">${companyLogo(j.c)}<div><b>${escapeHTML(j.t)}</b><span>${escapeHTML(j.c)} · ${escapeHTML(j.l)}</span><strong>${escapeHTML(j.s)}</strong></div>${icon('chevron',17)}</a>`).join('')}<div class="opportunity-footer">${icon('check',17)} Tìm việc theo kỹ năng và kinh nghiệm của bạn</div></aside>`;
}
function jobCard(j,i) {
 return `<article class="card job"><div class="job-card-top">${companyLogo(j.c)}<div class="job-identity"><a class="job-title" href="#job-${i}"><h3>${escapeHTML(j.t)}</h3></a><div class="company-name">${escapeHTML(j.c)}</div></div><button class="save-job${S.saved[i]?' saved':''}" data-sv="${i}" aria-label="${S.saved[i]?'Bỏ lưu việc làm':'Lưu việc làm'}">${icon('bookmark',19)}</button></div><div class="job-meta"><span>${icon('pin',16)}${escapeHTML(j.l)}</span><span>${icon('bag',16)}Toàn thời gian</span><span>${icon('clock',16)}Từ ${j.y} năm kinh nghiệm</span></div><div class="job-tags">${tags(j.k)}</div><div class="job-card-bottom"><strong>${escapeHTML(j.s)}<small>/ tháng</small></strong><a href="#job-${i}" class="job-detail-link">Xem chi tiết</a></div></article>`;
}
function filteredJobs() {
 return J.map((j,i)=>[j,i]).filter(([j])=>(j.t+j.c+j.k.join()).toLowerCase().includes(S.q.toLowerCase())&&(!S.loc||j.l===S.loc)&&(!S.exp||(S.exp==='junior'?j.y<2:S.exp==='mid'?j.y>=2&&j.y<=3:j.y>=4))).sort((a,b)=>S.sort==='salary'?parseInt(b[0].s)-parseInt(a[0].s):a[1]-b[1]);
}
function jl() {
 const found=filteredJobs();
 return found.map(([j,i])=>jobCard(j,i)).join('')||`<div class="card empty-state">${icon('search',38)}<h3>Chưa tìm thấy công việc phù hợp</h3><p class="mu">Thử từ khóa khác hoặc mở rộng bộ lọc tìm kiếm.</p><button class="btn o" data-reset-search>Đặt lại bộ lọc</button></div>`;
}
const search=()=>`<div class="sb"><div class="search-keyword">${icon('search',21)}<input id="q" aria-label="Từ khóa tìm việc" placeholder="Vị trí, kỹ năng hoặc tên công ty" value="${escapeHTML(S.q)}"></div><div class="search-location">${icon('pin',20)}<select id="loc" aria-label="Địa điểm làm việc"><option value="">Tất cả địa điểm</option>${['Hà Nội','TP.HCM','Đà Nẵng'].map(x=>`<option${S.loc===x?' selected':''}>${x}</option>`).join('')}</select></div><a class="btn" href="#jobs">Tìm việc ngay</a></div>`;

const V={
home:()=>`<section class="recruit-hero"><div class="hero-copy"><span class="eyebrow">NỀN TẢNG KẾT NỐI VIỆC LÀM</span><h1>Tìm đúng việc.<br><span>Vững bước tương lai.</span></h1><p>Cơ hội mới bắt đầu từ một tìm kiếm.<br>Kết nối với công việc phù hợp với kỹ năng và mong muốn của bạn.</p><div class="hero-stats"><span><b>${J.length}</b> vị trí đang tuyển</span><span><b>${new Set(J.map(j=>j.c)).size}</b> doanh nghiệp</span><span><b>${new Set(J.map(j=>j.l)).size}</b> thành phố</span></div></div>${heroArt()}<div class="hero-search"><h2>Bạn muốn làm công việc gì?</h2>${search()}<div class="popular-search"><span>Từ khóa phổ biến:</span>${['Kinh doanh','Marketing','Kế toán','Java'].map(x=>`<button data-search-term="${x}">${x}</button>`).join('')}</div></div></section><section class="trusted-companies"><span>KHÁM PHÁ CƠ HỘI TẠI CÁC DOANH NGHIỆP</span><div>${['FPT Software','VNG Corp','MoMo','Tiki','Viettel','VinAI'].map(name=>`<a href="#jobs" data-company="${escapeHTML(name)}">${companyLogo(name)}</a>`).join('')}</div></section><section class="home-section">${sectionHeading('Việc làm nổi bật','Những cơ hội để bạn bắt đầu chương tiếp theo trong sự nghiệp.',`<a class="btn o" href="#jobs">Xem tất cả việc làm</a>`)}<div class="grid featured-jobs">${J.map(jobCard).join('')}</div></section><section class="home-section">${sectionHeading('Khám phá theo chuyên môn','Bắt đầu tìm kiếm từ thế mạnh của bạn.')}<div class="category-grid">${[['bag','Kinh doanh','Kinh doanh / Bán hàng'],['grid','Marketing','Marketing / Truyền thông'],['file','Kế toán','Kế toán / Kiểm toán'],['code','Java','Công nghệ thông tin']].map(([glyph,key,title])=>`<a href="#jobs" class="category-card" data-search-term="${key}"><span class="category-icon">${icon(glyph,26)}</span><div><h3>${title}</h3><span class="mu">${J.filter(j=>(j.t+j.k.join()).includes(key)).length} vị trí phù hợp</span></div></a>`).join('')}</div></section><section class="career-banner"><span class="banner-icon" aria-hidden="true">${icon('file',64)}</span><div><span class="eyebrow">SẴN SÀNG CHO CƠ HỘI TIẾP THEO</span><h2>Hồ sơ chỉn chu. Tự tin ứng tuyển.</h2><p>Cập nhật kinh nghiệm và kỹ năng để tìm công việc phù hợp hơn.</p></div><a class="btn" href="ho-so-ung-vien.html">Hoàn thiện hồ sơ</a></section>`,
jobs:()=>`<section class="jobs-intro"><span class="eyebrow">TÌM VIỆC LÀM</span><h1>Công việc mới, cơ hội mới.</h1><p class="mu">Khám phá những vị trí phù hợp với kỹ năng và mong muốn của bạn.</p>${search()}</section><div class="job-board"><aside class="card filters"><div class="row sp"><h2>${icon('settings')} Bộ lọc tìm kiếm</h2><button class="text-button" data-reset-search>Đặt lại</button></div><label for="filter-experience">Kinh nghiệm yêu cầu</label><select id="filter-experience"><option value="">Tất cả kinh nghiệm</option value="junior"${S.exp==='junior'?' selected':''}>Dưới 2 năm</option><option value="mid"${S.exp==='mid'?' selected':''}>Từ 2 đến 3 năm</option><option value="senior"${S.exp==='senior'?' selected':''}>Từ 4 năm</option></select><h3>Địa điểm phổ biến</h3><div class="filter-options">${['Hà Nội','TP.HCM','Đà Nẵng'].map(x=>`<button class="filter-option${S.loc===x?' selected':''}" data-location="${x}"><span class="filter-square">${S.loc===x?'✓':''}</span>${x}</button>`).join('')}</div><h3>Kỹ năng</h3><div>${POOL.slice(0,6).map(x=>`<button class="chip${S.q===x?' on':''}" data-search-term="${x}">${x}</button>`).join('')}</div><div class="filter-tip">${icon('spark',24)}<h3>Để cơ hội tìm đến bạn</h3><p class="mu">Cập nhật hồ sơ để nhận gợi ý việc làm phù hợp hơn.</p><a class="btn o" href="ho-so-ung-vien.html">Cập nhật hồ sơ</a></div></aside><section class="job-results"><div class="results-toolbar"><p><b id="job-count">${filteredJobs().length}</b> việc làm phù hợp</p><label class="sort-control">Sắp xếp:<select id="job-sort"><option value="relevance">Phù hợp nhất</option><option value="salary"${S.sort==='salary'?' selected':''}>Mức lương cao</option></select></label></div><div class="grid" id="jl">${jl()}</div></section></div>`,
apps:()=>`${pageHeading('Hành trình ứng tuyển','Mỗi lần ứng tuyển là một bước gần hơn đến công việc phù hợp.','GÓC ỨNG VIÊN',`<a class="btn" href="#jobs">Tìm thêm việc làm</a>`)}<div class="kp">${metric('Đơn đã gửi',Object.keys(S.applied).length,'file','Theo dõi tiến trình ứng tuyển')}${metric('Lời mời phỏng vấn',S.iv.filter(x=>x.n===S.prof.cand[0]&&x.s!=='Đã hủy').length,'calendar','Cơ hội trò chuyện cùng doanh nghiệp')}${metric('Công việc đã lưu',Object.values(S.saved).filter(Boolean).length,'bookmark','Những cơ hội bạn quan tâm')}</div><section class="card application-list"><h2>Đơn ứng tuyển của tôi</h2>${Object.keys(S.applied).map(i=>`<div class="application-row"><div class="row">${companyLogo(J[i].c)}<div><h3><a href="#job-${i}">${escapeHTML(J[i].t)}</a></h3><span class="mu">${escapeHTML(J[i].c)} · ${escapeHTML(J[i].l)}</span></div></div><span class="tag wa">${S.applied[i]}</span><a class="text-link" href="#job-${i}">Xem công việc</a></div>`).join('')||'<div class="empty-state"><p>Bạn chưa gửi đơn ứng tuyển nào.</p><a class="btn" href="#jobs">Khám phá việc làm</a></div>'}</section><section class="card invitations"><h2>Lời mời phỏng vấn</h2>${S.iv.map((x,i)=>[x,i]).filter(([x])=>x.n===S.prof.cand[0]).map(([x,i])=>`<div class="application-row"><div class="row"><span class="metric-icon">${icon('calendar')}</span><div><h3>${x.d.replace('T',' · ')}</h3><span class="mu">${escapeHTML(x.f)}</span></div></div>${x.s==='Chờ phản hồi'?`<div class="row"><button class="btn s" data-ia="${i}" data-v="Đã xác nhận">Chấp nhận</button><button class="btn r s" data-ia="${i}" data-v="Từ chối">Từ chối</button></div>`:`<span class="tag ${x.s==='Đã xác nhận'?'ok':'er'}">${x.s}</span>`}</div>`).join('')||'<div class="empty-state compact"><p class="mu">Chưa có lời mời phỏng vấn. Lời mời mới sẽ xuất hiện tại đây.</p></div>'}</section>`,
dash:()=>`${pageHeading('Tổng quan tuyển dụng','Chào bạn, cùng tìm những nhân sự phù hợp cho đội ngũ hôm nay.','KHÔNG GIAN NHÀ TUYỂN DỤNG',`<a class="btn" href="#post">${icon('plus',18)} Đăng tin tuyển dụng</a>`)}<div class="kp">${metric('Tin đang tuyển','8','bag','Các vị trí đang mở')}${metric('Hồ sơ nhận được',C.length*18,'file','Ứng viên quan tâm đến bạn')}${metric('Hồ sơ mẫu đã so khớp',C.length*15,'spark','Hỗ trợ tìm đúng nhân tài')}${metric('Lịch hẹn mẫu','3','clock','Dữ liệu minh họa')}</div><div class="dashboard-grid"><section class="card"><div class="section-heading"><div><h2>Hiệu quả tuyển dụng</h2><p class="mu">Lượt ứng tuyển theo vị trí · Dữ liệu mẫu</p></div><span class="tag">Tổng quan</span></div><div class="hiring-bars">${J.slice(0,4).map((j,i)=>`<div><div class="row sp"><span>${j.t}</span><b>${[48,36,29,18][i]}</b></div><div class="bar-track"><i style="width:${[88,65,53,33][i]}%"></i></div></div>`).join('')}</div></section><section class="ai-promo"><span class="feature-icon">${icon('spark',30)}</span><span class="eyebrow">TRỢ LÝ TUYỂN DỤNG</span><h2>Đúng người.<br>Ít thời gian hơn.</h2><p>Demo so khớp từ khóa kỹ năng và số năm kinh nghiệm. Nhà tuyển dụng trực tiếp quyết định.</p><a class="btn" href="#screen">Khám phá AI lọc CV</a></section></div><section class="card recent-candidates"><div class="section-heading"><div><h2>Ứng viên trong danh sách</h2><p class="mu">Khám phá hồ sơ trước buổi trò chuyện tiếp theo.</p></div><a class="text-link" href="#screen">Xem tất cả</a></div>${C.slice(0,3).map(c=>`<div class="application-row"><div class="row">${av(c.n)}<div><h3>${c.n}</h3><span class="mu">${c.t} · ${c.y} năm kinh nghiệm</span></div></div><div>${tags(c.k.slice(0,2))}</div><a class="btn o s" href="#screen">Xem hồ sơ</a></div>`).join('')}</section>`,
post:()=>`${pageHeading('Đăng tin tuyển dụng','Một tin tuyển dụng rõ ràng giúp bạn kết nối với đúng ứng viên.','TUYỂN DỤNG')}<div class="post-layout"><section class="card post-form"><div class="form-section-title"><span>${icon('bag',22)}</span><div><h2>Thông tin tuyển dụng</h2><p class="mu">Mô tả cơ hội mà doanh nghiệp của bạn mang lại.</p></div></div><label>Chức danh tuyển dụng <span class="required">*</span></label><input placeholder="VD: Senior Java Developer" maxlength="150"><label>Mức lương <span class="required">*</span></label><input placeholder="VD: 25–40 triệu / tháng" maxlength="80"><label>Kỹ năng liên quan</label><div class="post-skills">${POOL.map(x=>`<button class="chip" type="button" data-post-skill="${x}" aria-pressed="false">${x}</button>`).join('')}</div><div class="form-actions"><span class="mu">Tin sẽ được gửi đến bộ phận kiểm duyệt.</span><button class="btn" data-demo-post>Gửi duyệt tin tuyển dụng</button></div></section><aside class="card posting-guide"><span class="feature-icon">${icon('file',26)}</span><h2>Một tin đăng hiệu quả</h2><ul><li>Dùng chức danh cụ thể, dễ tìm kiếm.</li><li>Công khai khoảng lương để tăng sự quan tâm.</li><li>Chọn những kỹ năng thực sự cần thiết.</li></ul><div class="notice">Bản demo giao diện. Tin gửi duyệt được lưu trong phiên trải nghiệm.</div></aside></div>`,
screen:()=>{const cr=S.cr,rs=results(),sh=Object.values(S.st).filter(x=>x==='sl').length;
return `${pageHeading('So khớp hồ sơ mẫu','Demo theo quy tắc kỹ năng và kinh nghiệm, chưa tích hợp AI.','SÀNG LỌC HỒ SƠ',`<span class="tag ok">Đã shortlist: ${sh}</span>`)}<div class="lay screening-layout"><div class="sticky"><section class="card"><div class="form-section-title"><span>${icon('settings')}</span><h2>Tiêu chí sàng lọc</h2></div><label>Vị trí tuyển dụng</label><select id="cj">${J.map((j,i)=>`<option value="${i}"${cr.job===i?' selected':''}>${j.t}</option>`).join('')}</select><label>Kỹ năng bắt buộc</label><div>${POOL.map(x=>`<button class="chip${cr.sk.includes(x)?' on':''}" data-sk="${x}">${x}</button>`).join('')}</div><label>Kinh nghiệm tối thiểu <b id="vy">${cr.y} năm</b></label><input type="range" id="ry" min="0" max="8" value="${cr.y}"><label>Kỹ năng / kinh nghiệm <b id="vw">${cr.w}/${100-cr.w}</b></label><input type="range" id="rw" min="10" max="90" step="10" value="${cr.w}"><label>Ngưỡng điểm hiển thị <b id="vt">${cr.th}</b></label><input type="range" id="rt" min="0" max="90" step="10" value="${cr.th}"><button type="button" class="drop" data-add>${icon('file',26)}<b>Thêm CV mẫu</b><span>${RES.length} hồ sơ mẫu có thể thêm · PDF, DOCX</span></button><button class="btn full-width" id="run">So khớp tiêu chí mẫu</button><p class="field-note">Bản demo tính điểm theo từ khóa và số năm kinh nghiệm, chưa tích hợp mô hình AI. Điểm tham khảo không dùng để tự động loại ứng viên.</p></section><section class="card screening-chat"><h2>${icon('spark')} Hỏi trợ lý</h2><div class="chat" id="cb">${S.chat.map(m=>`<div class="m${m.u?' u':''}">${escapeHTML(m.t)}</div>`).join('')}</div><div>${['Top 3','Ai thiếu Docker','Tóm tắt'].map(x=>`<button class="chip" data-q="${x}">${x}</button>`).join('')}</div><div class="row"><input id="ci" placeholder="Hỏi về danh sách ứng viên…"><button class="btn" id="cs">Gửi</button></div></section></div><section><div class="results-toolbar"><b>Hồ sơ ứng viên</b><span class="mu">${C.length} hồ sơ trong danh sách</span></div>${S.run?`<div class="card processing"><span class="feature-icon">${icon('spark',30)}</span><h2>Đang phân tích ${C.length} hồ sơ…</h2><div class="load"><i></i></div><span class="mu">Trích xuất kỹ năng · So khớp yêu cầu · Tính điểm</span></div>`:!S.ran?`<div class="card empty-state">${icon('people',42)}<h2>Sẵn sàng tìm người phù hợp</h2><p class="mu">Chọn tiêu chí và bấm “So khớp tiêu chí mẫu” để bắt đầu.</p></div>`:rs.map(resRow).join('')||'<div class="card empty-state"><h3>Chưa có hồ sơ đạt ngưỡng</h3><p class="mu">Thử điều chỉnh tiêu chí hoặc hạ ngưỡng điểm.</p></div>'}</section></div>`}
};

function resRow(r,k){const c=r.c,[vt,vc]=verdict(r.v),st=S.st[r.i],o=S.open==r.i,cc=r.v>=80?'var(--ok)':r.v>=60?'var(--pr)':r.v>=40?'var(--wa)':'var(--er)';
return `<div class="card res" data-o="${r.i}"><div class="row">${av(c.n)}<div style="flex:1;min-width:0"><div class="row wr" style="gap:8px"><h3>#${k+1} ${c.n}</h3><span class="tag ${vc}">${vt}</span>${st=='sl'?'<span class="tag ok">★ Shortlist</span>':st=='iv'?'<span class="tag">Đã mời PV</span>':st=='rj'?'<span class="tag er">Đã loại</span>':''}</div><span class="mu">${c.t} · ${c.y} năm KN · ${r.m.length}/${S.cr.sk.length} kỹ năng</span></div><div class="ring" style="--v:${r.v};--c:${cc}"><b>${r.v}</b></div></div>
${o?`<div class="det"><div class="ai">🤖 <b>So khớp theo quy tắc:</b> ${c.n} đáp ứng ${r.m.length}/${S.cr.sk.length} kỹ năng bắt buộc${r.miss.length?', còn thiếu '+r.miss.join(', '):''}. Kinh nghiệm ${c.y} năm ${c.y>=S.cr.y?'đạt':'thiếu '+(S.cr.y-c.y)+' năm so với'} yêu cầu. ${c.x}</div><div class="mu">Đáp ứng</div>${r.m.map(x=>`<span class="tag ok">✓ ${x}</span>`).join('')||'<span class="mu">Không có</span>'}<div class="mu" style="margin-top:8px">Còn thiếu</div>${r.miss.map(x=>`<span class="tag er">✕ ${x}</span>`).join('')||'<span class="mu">Không thiếu kỹ năng nào</span>'}<div class="mu" style="margin-top:8px">Học vấn: ${c.e} · Kỹ năng khác: ${c.k.filter(x=>!S.cr.sk.includes(x)).join(', ')||'—'}</div><div class="row" style="margin-top:12px"><button class="btn g s" data-a="sl" data-i="${r.i}">★ Shortlist</button><button class="btn s" data-a="iv" data-i="${r.i}">Mời phỏng vấn</button><button class="btn r s" data-a="rj" data-i="${r.i}">Loại</button></div></div>`:''}</div>`}
function reply(q){q=q.toLowerCase();const rs=results();if(!S.ran)return 'Hãy bấm “So khớp tiêu chí mẫu” trước để mình có dữ liệu nhé.';
if(q.includes('top'))return 'Top 3 ứng viên:\n'+rs.slice(0,3).map((r,i)=>`${i+1}. ${r.c.n} – ${r.v} điểm`).join('\n');
const sk=POOL.find(x=>q.includes(x.toLowerCase()));if(q.includes('thiếu')&&sk){const l=C.filter(c=>!c.k.includes(sk));return `${l.length} ứng viên chưa có ${sk}: `+l.map(c=>c.n).join(', ')}
if(q.includes('tóm')||q.includes('tổng')){const a=rs.filter(r=>r.v>=80).length,b=rs.filter(r=>r.v>=60&&r.v<80).length;return `Đã chấm ${C.length} CV: ${a} rất phù hợp, ${b} phù hợp. Gợi ý ưu tiên phỏng vấn: ${rs.slice(0,2).map(r=>r.c.n).join(' và ')}.`}
return 'Mình hiểu các câu như “top 3”, “ai thiếu Docker”, “tóm tắt”. Bạn thử lại nhé.'}
const ROLE={cand:'Ứng viên',emp:'Nhà tuyển dụng',adm:'Quản trị viên'};
const FLD={cand:['Họ tên','Vị trí mong muốn','Số điện thoại','Địa điểm','Kỹ năng (cách nhau dấu phẩy)','Giới thiệu bản thân'],emp:['Tên công ty','Ngành nghề','Quy mô','Website','Giới thiệu công ty'],adm:['Họ tên','Email']};
Object.assign(S,{user:null,am:'login',lr:'cand',err:'',
prof:{cand:['Nguyễn Văn A','Java Developer','0901 234 567','Hà Nội','Java, Spring Boot, PostgreSQL','Lập trình viên backend 3 năm kinh nghiệm.'],emp:['Công ty TNHH Giải pháp ABC','Công nghệ thông tin','100–500 nhân sự','abc.vn','Chuyên phát triển phần mềm doanh nghiệp.'],adm:['Quản trị hệ thống','admin@jobconnect.vn']},
cvs:[{n:'CV_NguyenVanA.pdf',d:1},{n:'CV_English.pdf',d:0}],
iv:[{n:'Lê Thu Hà',d:'2026-11-09T09:00',f:'Google Meet',s:'Đã xác nhận'},{n:'Vũ Khánh Linh',d:'2026-11-10T14:00',f:'Văn phòng',s:'Chờ phản hồi'}],
ch2:[{u:0,t:'Mình là trợ lý gợi ý việc làm. Mình dựa vào kỹ năng trong hồ sơ của bạn để tìm tin phù hợp. Hãy bấm một gợi ý bên dưới nhé!'}],
us:[{n:'Nguyễn Văn A',e:'a@mail.com',r:'cand',l:0},{n:'Công ty ABC',e:'hr@abc.vn',r:'emp',l:0},{n:'Trần Thị B',e:'b@mail.com',r:'cand',l:1},{n:'Lê Văn C',e:'c@jobconnect.vn',r:'adm',l:0}],
md:[{k:'Công ty',n:'Công ty XYZ Media',s:0},{k:'Công ty',n:'Startup Nova',s:0},{k:'Tin tuyển dụng',n:'Data Analyst – ABC',s:0},{k:'Tin tuyển dụng',n:'Sales Manager – XYZ',s:0},{k:'Báo cáo vi phạm',n:'Tin “Việc nhẹ lương cao” bị báo lừa đảo (5 lượt)',s:0}],
cat:{ind:['Công nghệ thông tin','Marketing','Kế toán','Thiết kế','Nhân sự'],sk:POOL.slice()},
lg:[{t:'08:50',u:'hr_abc',a:'Đăng tin Data Analyst'},{t:'08:31',u:'admin',a:'Cấp quyền kiểm duyệt cho Lê Văn C'}],ai:{th:70,w:60,on:1}});
const lg=a=>S.lg.unshift({t:new Date().toTimeString().slice(0,5),u:S.user?S.user.name:'khách',a});
const toast=t=>{const e=document.createElement('div');e.className='toast';e.textContent=t;document.body.appendChild(e);setTimeout(()=>e.remove(),2200)};
const mySk=()=>S.prof.cand[4].split(',').map(x=>x.trim()).filter(Boolean);
const mt=j=>{const s=mySk().map(x=>x.toLowerCase());return Math.round(100*j.k.filter(x=>s.includes(x.toLowerCase())).length/j.k.length)};
function reply2(q){q=q.toLowerCase();const rs=J.map(j=>({j,p:mt(j)})).sort((a,b)=>b.p-a.p),sk=mySk().map(s=>s.toLowerCase());
if(q.includes('lương')){const j=J.slice().sort((a,b)=>parseInt(b.s.split('–')[1])-parseInt(a.s.split('–')[1]))[0];return `Mức lương cao nhất: ${j.t} tại ${j.c} (${j.s}), phù hợp ${mt(j)}% với hồ sơ của bạn.`}
if(q.includes('học')||q.includes('kỹ năng')){const n={};J.forEach(j=>j.k.forEach(x=>{if(!sk.includes(x.toLowerCase()))n[x]=(n[x]||0)+1}));const t=Object.entries(n).sort((a,b)=>b[1]-a[1]).slice(0,3);return t.length?'Kỹ năng nên học thêm (được nhiều tin yêu cầu): '+t.map(x=>`${x[0]} (${x[1]} tin)`).join(', '):'Bạn đã có đủ các kỹ năng phổ biến!'}
return 'Top việc làm phù hợp nhất với hồ sơ của bạn:\n'+rs.slice(0,3).map((r,i)=>`${i+1}. ${r.j.t} – ${r.j.c} (${r.p}%)`).join('\n')}
Object.assign(V,{
login: () => {
  if (S.lr === 'adm') S.lr = 'cand';
  const register = S.am === 'reg';
  const forgot = S.am === 'forgot';
  const passwordField = (id, label, autocomplete, placeholder) => `
    <label for="${id}">${label}</label>
    <div class="auth-input auth-password">
      ${icon('lock', 18)}
      <input id="${id}" type="password" autocomplete="${autocomplete}" placeholder="${placeholder}" minlength="6" required>
      <button type="button" class="auth-visibility" aria-label="Hiện ${label.toLowerCase()}" aria-pressed="false" aria-controls="${id}">${icon('visibility', 19)}</button>
    </div>`;
  return `<div class="auth-layout">
    <section class="auth-content" aria-labelledby="auth-title">
      <div class="auth-welcome">
        <h1 id="auth-title">${forgot ? 'Quên mật khẩu' : register ? 'Tạo tài khoản' : 'Đăng nhập'}</h1>
        <p class="mu">${forgot ? 'Nhập email đã dùng để đăng ký tài khoản.' : register ? 'Chọn loại tài khoản và đăng ký bằng email.' : 'Dùng email để vào tài khoản của bạn.'}</p>
      </div>
      ${forgot ? `<form class="recovery-form">
        <label for="recovery-email">Email tài khoản</label>
        <div class="auth-input">${icon('mail',18)}<input id="recovery-email" type="email" autocomplete="email" placeholder="ban@example.com" maxlength="254" required></div>
        <button class="btn full-width" type="submit">Gửi yêu cầu khôi phục</button>
        <p class="field-note">Đây là bản mô phỏng, không gửi email khôi phục thực tế.</p>
      </form>
      <div id="recovery-status" class="notice recovery-status" role="status" tabindex="-1" hidden>
        <b>Đã tiếp nhận yêu cầu mô phỏng</b>
        <p>Bạn đã hoàn tất bước yêu cầu khôi phục trong bản demo. Hệ thống không gửi email và không thay đổi mật khẩu của bạn.</p>
      </div>` : `<form class="auth-fields" novalidate>
        <div class="role-picker" role="group" aria-label="Loại tài khoản">
          ${Object.keys(ROLE).filter(role => role !== 'adm').map(role => `
            <button type="button" class="role-option${S.lr === role ? ' on' : ''}" data-lr="${role}" aria-pressed="${S.lr === role}">
              ${icon(role === 'cand' ? 'user' : 'building', 17)}${ROLE[role]}
            </button>`).join('')}
        </div>
        ${register ? `<label for="lu">Họ và tên</label>
          <div class="auth-input">
            ${icon('user', 18)}<input id="lu" autocomplete="name" placeholder="Nhập họ và tên" required>
          </div>` : ''}
        <label for="le">Email</label>
        <div class="auth-input">
          ${icon('mail', 18)}<input id="le" type="email" autocomplete="email" placeholder="ban@example.com" required>
        </div>
        ${passwordField('lp', 'Mật khẩu', register ? 'new-password' : 'current-password', register ? 'Tối thiểu 6 ký tự' : 'Nhập mật khẩu')}
        ${register ? passwordField('lq', 'Xác nhận mật khẩu', 'new-password', 'Nhập lại mật khẩu') : ''}
        ${register ? '' : '<a class="auth-forgot" href="quen-mat-khau.html">Quên mật khẩu?</a>'}
        <div class="fe" role="alert" tabindex="-1">${escapeHTML(S.err)}</div>
        <button class="btn full-width" id="go" type="submit">${register ? 'Đăng ký' : 'Đăng nhập'}</button>
      </form>`}
      ${register || forgot ? '' : `<div class="auth-divider"><span>Hoặc</span></div>
        <button class="btn o full-width" id="demo" type="button">Dùng tài khoản demo ${ROLE[S.lr].toLowerCase()}</button>`}
      <p id="auth-switch" class="auth-switch">
        ${forgot ? '<a href="dang-nhap.html">Quay lại đăng nhập</a>' : register ? 'Đã có tài khoản? <a href="dang-nhap.html">Đăng nhập</a>' : 'Chưa có tài khoản? <a href="dang-ky.html">Đăng ký miễn phí</a>'}
      </p>
    </section>
    <section class="auth-story auth-career" aria-labelledby="auth-story-title">
      <div class="auth-story-copy">
        <p class="auth-kicker">CƠ HỘI MỚI, PHIÊN BẢN MỚI</p>
        <h2 id="auth-story-title">Hành trình tiếp theo<br> bắt đầu từ bạn.</h2>
        <p>Kết nối với công việc phù hợp và xây dựng tương lai mà bạn mong muốn.</p>
      </div>
      <img class="auth-career-art" src="assets/minh-hoa-su-nghiep.svg" alt="" width="480" height="430">
      <p class="auth-career-promise"><svg class="icon" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m12 2 9 4v6c0 5-9 10-9 10S3 17 3 12V6ZM8 12l3 3 5-6"/></svg><span>Hồ sơ của bạn. Cơ hội của bạn.</span></p>
    </section>
  </div>`;
},
profile:()=>{const f=FLD[S.role],p=S.prof[S.role],cand=S.role==='cand';return `${pageHeading(cand?'Hồ sơ của tôi':'Hồ sơ doanh nghiệp',cand?'Để nhà tuyển dụng hiểu hơn về năng lực và câu chuyện của bạn.':'Xây dựng hình ảnh chuyên nghiệp để thu hút những ứng viên phù hợp.',cand?'GÓC ỨNG VIÊN':'THÔNG TIN DOANH NGHIỆP')}<section class="profile-banner"><div class="profile-identity">${av(p[0],'width:78px;height:78px;font-size:25px')}<div><span class="eyebrow">${cand?'HỒ SƠ ỨNG VIÊN':'NHÀ TUYỂN DỤNG'}</span><h2>${escapeHTML(p[0])}</h2><p>${escapeHTML(cand?p[1]:p[1]+' · '+p[2])}</p></div></div><div class="profile-completion"><b>Thông tin hồ sơ</b><span>${p.filter(Boolean).length}/${p.length} mục đã cập nhật</span><div class="bar-track"><i style="width:${100*p.filter(Boolean).length/p.length}%"></i></div></div></section><div class="profile-layout"><section class="card"><div class="form-section-title"><span>${icon(cand?'user':'building',23)}</span><div><h2>${cand?'Thông tin cá nhân':'Thông tin công ty'}</h2><p class="mu">${escapeHTML(S.user.email)}</p></div></div><div class="profile-fields">${f.map((x,i)=>`<div class="${i===f.length-1?'wide':''}"><label>${x}</label>${i===f.length-1&&S.role!=='adm'?`<textarea data-pf="${i}" rows="5">${escapeHTML(p[i])}</textarea>`:`<input data-pf="${i}" value="${escapeHTML(p[i])}">`}</div>`).join('')}</div><div class="form-actions"><span class="mu">Giữ thông tin của bạn luôn mới.</span><button class="btn" id="sp">Lưu thay đổi</button></div></section><aside>${cand?`<section class="card"><div class="section-heading"><div><h2>CV của tôi</h2><span class="mu">${S.cvs.length} hồ sơ</span></div><a class="btn o s" href="tao-cv.html">Tạo CV mới</a></div>${S.cvs.map((c,i)=>`<div class="cv-row"><span class="cv-file">${icon('file',25)}</span><div><b>${escapeHTML(c.n)}</b>${c.d?'<span class="tag ok">Mặc định</span>':''}<div class="row">${c.d?'':`<button class="text-button" data-cd="${i}">Đặt mặc định</button>`}<button class="text-button danger" data-cx="${i}">Xóa</button></div></div></div>`).join('')}<button class="btn o full-width" id="cu">Thêm CV mẫu</button><p class="field-note">Thêm hồ sơ mẫu để trải nghiệm quản lý CV.</p></section>${savedCard()}`:''}<section class="card password-card"><h2>Bảo mật tài khoản</h2><p class="mu">Cập nhật mật khẩu của bạn.</p><label for="p0">Mật khẩu hiện tại</label><input id="p0" type="password" autocomplete="current-password" placeholder="Nhập mật khẩu hiện tại"><label for="p1">Mật khẩu mới</label><input id="p1" type="password" autocomplete="new-password" placeholder="Tối thiểu 6 ký tự"><button class="btn o full-width" id="pw">Cập nhật mật khẩu</button></section></aside></div>`},
ai:()=>{const sk=mySk(),rs=J.map((j,i)=>({j,i,p:mt(j)})).sort((a,b)=>b.p-a.p);return `${pageHeading('Cơ hội dành riêng cho bạn','Cùng trợ lý khám phá những công việc phù hợp với thế mạnh của bạn.','TRỢ LÝ NGHỀ NGHIỆP')}<div class="skills-summary"><span class="feature-icon">${icon('spark',25)}</span><div><b>Thế mạnh trong hồ sơ của bạn</b><div>${tags(sk)||'<span class="mu">Hãy cập nhật kỹ năng trong hồ sơ.</span>'}</div></div><a class="text-link" href="#profile">Cập nhật kỹ năng</a></div><div class="lay candidate-ai-layout"><section class="card sticky"><h2>${icon('spark')} Trò chuyện cùng trợ lý</h2><p class="mu">Tìm hướng đi tiếp theo cho sự nghiệp.</p><div class="chat" id="cb">${S.ch2.map(m=>`<div class="m${m.u?' u':''}">${escapeHTML(m.t)}</div>`).join('')}</div><div>${['Gợi ý việc phù hợp','Việc lương cao nhất','Kỹ năng nên học thêm'].map(x=>`<button class="chip" data-q2="${x}">${x}</button>`).join('')}</div><div class="row"><input id="ci2" placeholder="Bạn muốn tìm công việc thế nào?"><button class="btn" id="cs2">Gửi</button></div><p class="field-note">Gợi ý mô phỏng dựa trên kỹ năng trong hồ sơ.</p></section><section><div class="section-heading"><h2>Gợi ý phù hợp nhất</h2><span class="mu">${rs.slice(0,4).length} cơ hội</span></div>${rs.slice(0,4).map(r=>`<article class="card recommended-job"><div class="row sp"><div class="row">${companyLogo(r.j.c)}<div><h3><a href="#job-${r.i}">${r.j.t}</a></h3><span class="mu">${r.j.c} · ${r.j.l}</span></div></div><span class="tag ${r.p>=70?'ok':r.p>=40?'wa':'er'}">${r.p}% phù hợp</span></div><div class="recommendation-skills">${r.j.k.map(x=>`<span class="tag ${sk.some(s=>s.toLowerCase()===x.toLowerCase())?'ok':''}">${x}</span>`).join('')}</div><div class="row sp"><b class="salary">${r.j.s}</b><a class="btn o s" href="#job-${r.i}">Xem công việc</a></div></article>`).join('')}</section></div>`},
interview:()=>{const names=[S.prof.cand[0],...C.map(c=>c.n)],list=S.iv.map((x,i)=>({...x,i})).sort((a,b)=>a.d.localeCompare(b.d));return `${pageHeading('Lịch phỏng vấn','Sắp xếp những cuộc trò chuyện để hiểu hơn về ứng viên.','QUẢN LÝ TUYỂN DỤNG',`<span class="tag">${list.filter(x=>x.s!=='Đã hủy').length} lịch trong danh sách</span>`)}<div class="lay"><section class="card"><div class="form-section-title"><span>${icon('calendar',23)}</span><h2>Tạo lịch phỏng vấn</h2></div><label>Ứng viên</label><select id="ic">${names.map(n=>`<option>${escapeHTML(n)}</option>`).join('')}</select><label>Ngày và giờ</label><input type="datetime-local" id="id"><label>Hình thức phỏng vấn</label><select id="if"><option>Google Meet</option><option>Văn phòng</option><option>Điện thoại</option></select><div class="fe" id="ie" role="alert"></div><button class="btn full-width" id="si">Gửi lời mời phỏng vấn</button><p class="field-note">Ứng viên có thể phản hồi trong mục Đơn ứng tuyển.</p></section><section>${sectionHeading('Danh sách lịch hẹn','Theo dõi thời gian và phản hồi của ứng viên.')}${list.map(x=>`<article class="card interview-card"><div class="date-tile"><b>${x.d.slice(8,10)}</b><span>THÁNG ${x.d.slice(5,7)}</span></div><div class="interview-info"><h3>${escapeHTML(x.n)}</h3><div class="job-meta"><span>${icon('clock',15)}${x.d.slice(11)} · ${x.d.slice(0,10)}</span><span>${icon('calendar',15)}${x.f}</span></div><span class="tag ${x.s==='Đã xác nhận'?'ok':x.s==='Chờ phản hồi'?'wa':'er'}">${x.s}</span></div>${x.s==='Đã hủy'?'':`<button class="btn r s" data-ix="${x.i}">Hủy lịch</button>`}</article>`).join('')||'<div class="card empty-state"><p class="mu">Chưa có lịch phỏng vấn.</p></div>'}</section></div>`},
users:()=>`${pageHeading('Quản lý người dùng','Quản lý tài khoản, trạng thái hoạt động và quyền truy cập.','QUẢN TRỊ HỆ THỐNG')}<div class="kp">${metric('Tài khoản',S.us.length,'people')}${metric('Đang hoạt động',S.us.filter(u=>!u.l).length,'user')}${metric('Tài khoản đã khóa',S.us.filter(u=>u.l).length,'shield')}</div><section class="card table-card"><div class="section-heading"><h2>Tất cả tài khoản</h2><span class="mu">${S.us.length} người dùng</span></div><div class="tw"><table><thead><tr><th>Người dùng</th><th>Email</th><th>Vai trò</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>${S.us.map((u,i)=>`<tr><td><div class="row">${av(u.n)}<b>${escapeHTML(u.n)}</b></div></td><td class="mu">${escapeHTML(u.e)}</td><td><select data-ur="${i}" aria-label="Vai trò của ${escapeHTML(u.n)}">${Object.keys(ROLE).map(k=>`<option value="${k}"${u.r===k?' selected':''}>${ROLE[k]}</option>`).join('')}</select></td><td><span class="tag ${u.l?'er':'ok'}">${u.l?'Đã khóa':'Hoạt động'}</span></td><td><button class="btn o s" data-lk="${i}">${u.l?'Mở khóa':'Khóa'}</button></td></tr>`).join('')}</tbody></table></div></section>`,
moderate:()=>`${pageHeading('Trung tâm kiểm duyệt','Giữ môi trường tuyển dụng minh bạch và đáng tin cậy.','QUẢN TRỊ NỘI DUNG',`<span class="tag wa">${S.md.filter(x=>!x.s).length} mục chờ xử lý</span>`)}${['Công ty','Tin tuyển dụng','Báo cáo vi phạm'].map((k,section)=>`<section class="card moderation-section"><div class="section-heading"><h2>${icon(['building','bag','shield'][section])} ${k}</h2><span class="mu">${S.md.filter(x=>x.k===k).length} mục</span></div>${S.md.map((x,i)=>x.k===k?`<div class="moderation-row"><div class="row"><span class="list-icon">${icon(['building','bag','shield'][section])}</span><div><h3>${escapeHTML(x.n)}</h3><span class="mu">${x.s?'Đã hoàn tất kiểm duyệt':'Đang chờ bộ phận quản trị xem xét'}</span></div></div>${x.s?`<span class="tag ${x.s===1?'ok':'er'}">${x.s===1?'Đã duyệt':'Đã từ chối'}</span>`:`<div class="row"><button class="btn s" data-md="${i}" data-v="1">${k==='Báo cáo vi phạm'?'Xử lý':'Duyệt'}</button><button class="btn r s" data-md="${i}" data-v="2">${k==='Báo cáo vi phạm'?'Bỏ qua':'Từ chối'}</button></div>`}</div>`:'').join('')}</section>`).join('')}`,
catalog:()=>`${pageHeading('Ngành nghề & kỹ năng','Duy trì danh mục nhất quán cho tin tuyển dụng và hồ sơ ứng viên.','QUẢN LÝ DANH MỤC')}<section class="card catalog-add"><h2>Thêm vào danh mục</h2><div class="catalog-form"><div><label for="nk">Loại danh mục</label><select id="nk"><option value="ind">Ngành nghề</option><option value="sk">Kỹ năng</option></select></div><div><label for="ni">Tên danh mục</label><input id="ni" placeholder="Nhập tên ngành nghề hoặc kỹ năng"></div><button class="btn" id="ac">Thêm danh mục</button></div></section><div class="two">${[['ind','Ngành nghề','building'],['sk','Kỹ năng','code']].map(([key,title,glyph])=>`<section class="card catalog-section"><div class="section-heading"><h2>${icon(glyph)} ${title}</h2><span class="tag">${S.cat[key].length} mục</span></div><div class="catalog-tags">${S.cat[key].map((x,i)=>`<span class="catalog-tag">${escapeHTML(x)}<button data-rm="${key}" data-i="${i}" aria-label="Xóa ${escapeHTML(x)}">×</button></span>`).join('')}</div></section>`).join('')}</div>`,
reports:()=>`${pageHeading('Báo cáo & thống kê','Theo dõi hoạt động và bức tranh tổng quan của nền tảng.','DỮ LIỆU MẪU',`<button class="btn o" id="ex">Xuất báo cáo demo</button>`)}<div class="kp">${metric('Người dùng',(12480+S.us.length).toLocaleString('vi-VN'),'people')}${metric('Tin đang tuyển','1.236','bag')}${metric('Ứng tuyển / tháng','9.870','file')}${metric('Doanh nghiệp','412','building')}</div><section class="card report-chart"><div class="section-heading"><div><h2>Xu hướng ứng tuyển</h2><p class="mu">Lượt ứng tuyển 6 tháng gần nhất · Số liệu minh họa</p></div><span class="chart-legend"><i></i> Lượt ứng tuyển</span></div><div class="chart-area"><div class="chart-lines"><span>10.000</span><span>7.500</span><span>5.000</span><span>2.500</span><span>0</span></div><div class="chart-columns">${[42,53,60,67,79,100].map((value,i)=>`<div><b>${[4200,5300,6000,6700,7900,9870][i].toLocaleString('vi-VN')}</b><div class="chart-bar" style="height:${value*2}px"></div><span>Tháng ${i+6}</span></div>`).join('')}</div></div></section>`,
aicfg:()=>`${pageHeading('Cấu hình trợ lý AI','Điều chỉnh tham số và theo dõi hoạt động của mô-đun sàng lọc.','CẤU HÌNH HỆ THỐNG')}<div class="lay"><section class="card"><div class="form-section-title"><span>${icon('settings',23)}</span><h2>Tham số chấm điểm</h2></div><label>Ngưỡng điểm đạt <b id="at">${S.ai.th}</b></label><input type="range" id="ar" min="30" max="95" value="${S.ai.th}"><p class="field-note">Điểm tối thiểu để một hồ sơ đạt yêu cầu.</p><label>Trọng số kỹ năng <b id="aw">${S.ai.w}%</b></label><input type="range" id="am" min="10" max="90" step="10" value="${S.ai.w}"><p class="field-note">Phần trọng số còn lại dành cho kinh nghiệm.</p><div class="module-status"><div><b>Trạng thái mô-đun</b><p class="mu">Bật hoặc tắt trợ lý sàng lọc</p></div><button class="chip${S.ai.on?' on':''}" id="ao" aria-pressed="${!!S.ai.on}">${S.ai.on?'Đang bật':'Đang tắt'}</button></div><button class="btn full-width" id="sa">Lưu cấu hình</button></section><section class="card"><div class="section-heading"><div><h2>Giám sát hoạt động</h2><p class="mu">Dữ liệu mô phỏng trong ngày</p></div><span class="tag ok">Ổn định</span></div><div class="two monitoring-metrics">${metric('Yêu cầu','3.214','spark')}${metric('Độ trễ trung bình','1,2s','clock')}${metric('Tỷ lệ lỗi','0,4%','shield')}${metric('CV đã chấm','1.870','file')}</div><div class="notice">Các tham số được lưu trong phiên trải nghiệm, chưa áp dụng cho hệ thống AI thực tế.</div></section></div>`,
logs:()=>`${pageHeading('Nhật ký hệ thống','Theo dõi những thay đổi và hoạt động trong phiên trải nghiệm.','GIÁM SÁT HOẠT ĐỘNG')}<section class="card table-card"><div class="section-heading"><h2>Hoạt động gần đây</h2><span class="tag">${Math.min(S.lg.length,30)} bản ghi</span></div><div class="tw"><table><thead><tr><th>Thời gian</th><th>Người thực hiện</th><th>Hoạt động</th></tr></thead><tbody>${S.lg.slice(0,30).map(l=>`<tr><td><span class="log-time">${icon('clock',16)}${escapeHTML(l.t)}</span></td><td><b>${escapeHTML(l.u)}</b></td><td>${escapeHTML(l.a)}</td></tr>`).join('')}</tbody></table></div></section>`
});

const CV_TEMPLATES = [
 ['modern', 'Hiện đại', 'Hai cột, điểm nhấn xanh'],
 ['professional', 'Chuyên nghiệp', 'Rõ ràng, chỉn chu'],
 ['minimal', 'Tối giản', 'Gọn gàng, dễ đọc']
];
const CV_FIELDS = [
 {name:'name', label:'Họ và tên', type:'text', placeholder:'Nguyễn Minh Anh', max:100, required:true, autocomplete:'name'},
 {name:'title', label:'Vị trí ứng tuyển', type:'text', placeholder:'Chuyên viên Marketing', max:120, required:true, autocomplete:'organization-title'},
 {name:'email', label:'Email', type:'email', placeholder:'minhanh@email.com', max:254, required:true, autocomplete:'email'},
 {name:'phone', label:'Số điện thoại', type:'tel', placeholder:'0901 234 567', max:30, autocomplete:'tel'},
 {name:'location', label:'Địa điểm', type:'text', placeholder:'TP. Hồ Chí Minh', max:160, autocomplete:'address-level2'},
 {name:'summary', label:'Mục tiêu nghề nghiệp', type:'textarea', placeholder:'Giới thiệu thế mạnh và định hướng công việc của bạn trong 2–3 câu.', max:2000},
 {name:'experience', label:'Kinh nghiệm làm việc', type:'textarea', placeholder:'Vị trí · Công ty · Thời gian\nMô tả công việc và thành tựu nổi bật. Mỗi kinh nghiệm viết thành một đoạn.', max:2000},
 {name:'education', label:'Học vấn', type:'textarea', placeholder:'Trường · Chuyên ngành · Thời gian\nBằng cấp hoặc thành tích nổi bật.', max:2000},
 {name:'skills', label:'Kỹ năng', type:'textarea', placeholder:'Viết nội dung, phân tích dữ liệu, làm việc nhóm…', max:2000}
];
function cvDraft(value) {
 const draft = {template:CV_TEMPLATES.some(([id]) => id === value?.template) ? value.template : 'modern'};
 for (const field of CV_FIELDS) draft[field.name] = typeof value?.[field.name] === 'string' ? value[field.name].slice(0, field.max) : '';
 return draft;
}
function cvPreview(value, created = false) {
 const draft = cvDraft(value);
 const text = (name, fallback) => escapeHTML(draft[name].trim() || fallback);
 const section = name => {
  const field = CV_FIELDS.find(field => field.name === name);
  if (created && !draft[name].trim()) return '';
  return `<section class="cv-section cv-${name}"><h3>${field.label}</h3><p${draft[name].trim() ? '' : ' class="cv-example"'}>${text(name, field.placeholder)}</p></section>`;
 };
 const contact = ['email','phone','location'].filter(name => !created || draft[name].trim()).map(name => `<span${draft[name].trim() ? '' : ' class="cv-example"'}>${text(name, CV_FIELDS.find(field => field.name === name).placeholder)}</span>`).join('');
 return `<article class="cv-sheet ${draft.template}" aria-label="Nội dung CV">
  <header class="cv-sheet-header"><h2>${text('name', 'HỌ VÀ TÊN CỦA BẠN')}</h2><p>${text('title', 'Vị trí bạn muốn ứng tuyển')}</p></header>
  <div class="cv-contact">${contact}</div>
  ${section('summary')}${section('experience')}${section('education')}${section('skills')}
 </article>`;
}
V.cv = () => {
 S.cv = cvDraft(S.cv);
 const field = config => `<div class="cv-field${['email','phone'].includes(config.name) ? ' compact' : ''}">
  <label for="cv-${config.name}">${config.label}${config.required ? ' <span class="required" aria-hidden="true">*</span>' : ''}</label>
  ${config.type === 'textarea'
   ? `<textarea id="cv-${config.name}" name="${config.name}" rows="4" maxlength="${config.max}" placeholder="${escapeHTML(config.placeholder)}">${escapeHTML(S.cv[config.name])}</textarea>`
   : `<input id="cv-${config.name}" name="${config.name}" type="${config.type}" autocomplete="${config.autocomplete}" maxlength="${config.max}" placeholder="${escapeHTML(config.placeholder)}" value="${escapeHTML(S.cv[config.name])}"${config.required ? ' required' : ''}>`}
 </div>`;
 return `${pageHeading('Một chiếc CV. Nhiều cơ hội mới.', 'Chọn mẫu bạn thích, kể câu chuyện của bạn và tạo CV sẵn sàng ứng tuyển.', 'CÔNG CỤ TẠO CV', '<a class="btn o" href="ho-so-ung-vien.html">Quay lại hồ sơ</a>')}
 <form id="cv-builder" method="post">
  <fieldset class="cv-template-picker"><legend><span class="cv-step">1</span> Chọn mẫu CV</legend>
   ${CV_TEMPLATES.map(([id, title, description]) => `<label class="cv-template-option"><span class="cv-mini ${id}" aria-hidden="true"><i></i><i></i><i></i><i></i></span><span class="cv-template-copy"><b>${title}</b><small>${description}</small></span><input type="radio" name="template" value="${id}"${S.cv.template === id ? ' checked' : ''}></label>`).join('')}
  </fieldset>
  <div class="cv-workspace">
   <section class="card cv-editor" aria-labelledby="cv-editor-title">
    <h2 id="cv-editor-title"><span class="cv-step">2</span> Thông tin của bạn</h2>
    <p class="mu">Các mục có dấu <span class="required">*</span> là bắt buộc.</p>
    <h3>Thông tin cá nhân</h3><div class="cv-fields">${CV_FIELDS.slice(0,5).map(field).join('')}</div>
    <h3>Hành trình nghề nghiệp</h3><p class="field-note">Mỗi ý viết trên một dòng để CV dễ đọc hơn.</p><div class="cv-fields">${CV_FIELDS.slice(5).map(field).join('')}</div>
    <button class="btn full-width" type="submit">${icon('check',18)} Tạo CV</button>
    <p class="field-note cv-draft-note">Bản nháp được giữ trong phiên trình duyệt này.</p>
   </section>
   <section class="cv-preview-panel" aria-labelledby="cv-preview-title">
    <div class="cv-preview-toolbar"><div><h2 id="cv-preview-title" tabindex="-1"><span class="cv-step">3</span> Xem trước CV</h2><p class="mu">Nội dung cập nhật ngay khi bạn nhập.</p></div><button class="btn o s" type="button" data-cv-print disabled>In / Lưu PDF</button></div>
    <p id="cv-status" class="cv-status" role="status">Điền thông tin để thay nội dung gợi ý trong mẫu.</p>
    <div id="cv-preview">${cvPreview(S.cv)}</div>
   </section>
  </div>
 </form>`;
};
document.addEventListener('input', event => {
 const form = event.target.closest('#cv-builder');
 if (!form) return;
 const name = event.target.name;
 if (name !== 'template' && !CV_FIELDS.some(field => field.name === name)) return;
 event.target.setCustomValidity('');
 S.cv = cvDraft({...S.cv, [name]:event.target.value});
 $('cv-preview').innerHTML = cvPreview(S.cv);
 form.querySelector('[data-cv-print]').disabled = true;
 $('cv-status').textContent = 'Bản xem trước đã cập nhật. Bấm “Tạo CV” khi bạn đã sẵn sàng.';
});
document.addEventListener('submit', event => {
 if (!event.target.matches('#cv-builder')) return;
 event.preventDefault();
 for (const field of CV_FIELDS.filter(field => field.required)) {
  const input = event.target.elements.namedItem(field.name);
  input.setCustomValidity(input.value.trim() ? '' : `Vui lòng nhập ${field.label.toLowerCase()}.`);
 }
 if (!event.target.reportValidity()) return;
 $('cv-preview').innerHTML = cvPreview(S.cv, true);
 event.target.querySelector('[data-cv-print]').disabled = false;
 $('cv-status').textContent = 'CV của bạn đã sẵn sàng. Chọn “In / Lưu PDF” để xuất CV.';
 $('cv-preview-title').focus({preventScroll:true});
 $('cv-preview-title').scrollIntoView({block:'start', behavior:'smooth'});
});
document.addEventListener('click', event => {
 if (event.target.closest('[data-cv-print]:not(:disabled)')) print();
});

const ADDR={'FPT Software':'Tòa nhà FPT, 17 Duy Tân, Cầu Giấy, Hà Nội','VNG Corp':'Z06 Đường số 13, Tân Thuận Đông, Quận 7, TP.HCM','MoMo':'8 Hoàng Văn Thái, Tân Phú, Quận 7, TP.HCM','Tiki':'Tòa nhà Lotte Center, 54 Liễu Giai, Ba Đình, Hà Nội','Viettel':'1 Giang Văn Minh, Kim Mã, Ba Đình, Hà Nội','VinAI':'Khu CNTT tập trung, Hòa Hải, Ngũ Hành Sơn, Đà Nẵng'};
function mapBox(j){const a=ADDR[j.c]||j.l,q=encodeURIComponent(j.c+' '+a);
return `<h2 style='margin-top:16px'>Địa điểm làm việc</h2><div class='row' style='align-items:flex-start;margin-bottom:10px'><span style='font-size:18px'>📍</span><div><b>${j.c}</b><div class='mu'>${a}</div></div></div><svg viewBox='0 0 600 260' style='width:100%;height:auto;border-radius:12px;border:1px solid var(--bd);background:var(--bg)' role='img' aria-label='Bản đồ vị trí công ty'><path d='M0 200 C150 170 250 240 600 190' stroke='#06b6d4' stroke-opacity='.35' stroke-width='26' fill='none'/><rect x='430' y='20' width='130' height='80' rx='14' fill='#10b981' fill-opacity='.22'/><g stroke='var(--mu)' stroke-opacity='.3' fill='none'><path d='M0 90H600' stroke-width='10'/><path d='M0 150H600' stroke-width='5'/><path d='M120 0V260' stroke-width='5'/><path d='M300 0V260' stroke-width='10'/><path d='M470 0V260' stroke-width='5'/><path d='M0 40L600 120' stroke-width='3'/></g><g fill='var(--sf)' stroke='var(--bd)'><rect x='140' y='100' width='60' height='40' rx='5'/><rect x='215' y='100' width='70' height='40' rx='5'/><rect x='320' y='100' width='60' height='40' rx='5'/><rect x='320' y='20' width='60' height='60' rx='5'/><rect x='140' y='20' width='60' height='55' rx='5'/><rect x='490' y='110' width='60' height='36' rx='5'/></g><circle cx='300' cy='108' r='30' fill='var(--er)' fill-opacity='.15'/><path d='M300 62c-22 0-38 16-38 38 0 28 38 64 38 64s38-36 38-64c0-22-16-38-38-38z' fill='var(--er)'/><circle cx='300' cy='100' r='13' fill='#fff'/><rect x='215' y='176' width='170' height='30' rx='9' fill='var(--sf)' stroke='var(--bd)'/><text x='300' y='196' text-anchor='middle' font-size='13' font-weight='700' fill='var(--tx)'>${j.c}</text></svg><div class='row wr' style='margin-top:10px'><a class='btn s' target='_blank' rel='noopener' href='https://www.google.com/maps/search/?api=1&query=${q}'>Mở Google Maps</a><a class='btn o s' target='_blank' rel='noopener' href='https://www.google.com/maps/dir/?api=1&destination=${q}'>Chỉ đường</a></div><p class='mu' style='margin:8px 0 0'>Bản đồ minh họa vị trí; bấm “Mở Google Maps” để xem bản đồ thật.</p>`}
function savedCard(){const l=J.map((j,i)=>[j,i]).filter(([j,i])=>S.saved[i]);
return `<div class='card' style='margin-bottom:14px'><h2>Công việc đã lưu (${l.length})</h2>${l.map(([j,i])=>`<div class='row sp wr' style='padding:10px 0;border-bottom:1px solid var(--bd)'><div class='row'>${av(j.c,'width:38px;height:38px;font-size:13px')}<div><b>${j.t}</b><div class='mu'>${j.c} · ${j.l} · ${j.s}</div></div></div><span class='row'><a class='btn s' href='#job-${i}'>Chi tiết</a><button class='btn r s' data-sv='${i}'>Bỏ lưu</button></span></div>`).join('')||`<p class='mu' style='margin:0'>Bạn chưa lưu công việc nào. <a href='#jobs' style='color:var(--pr)'>Tìm việc ngay</a></p>`}</div>`}
function jobDetail(i) {
 const j=J[i];if(!j)return '<div class="card empty-state"><h1>Không tìm thấy công việc</h1><a class="btn" href="#jobs">Khám phá việc làm</a></div>';
 return `<div class="breadcrumbs"><a href="#jobs">Việc làm</a><span>/</span><span>${escapeHTML(j.t)}</span></div><section class="card job-detail-hero"><div class="detail-company">${companyLogo(j.c)}<div><span class="eyebrow">${escapeHTML(j.c)}</span><h1>${escapeHTML(j.t)}</h1><div class="job-meta"><span>${icon('pin',17)}${j.l}</span><span>${icon('bag',17)}Toàn thời gian</span></div></div></div><div class="detail-facts"><div><span>${icon('wallet',23)}</span><div><small>Mức lương</small><b>${j.s}</b></div></div><div><span>${icon('bag',23)}</span><div><small>Kinh nghiệm</small><b>Từ ${j.y} năm</b></div></div><div><span>${icon('pin',23)}</span><div><small>Địa điểm</small><b>${j.l}</b></div></div></div><div class="detail-actions">${S.applied[i]?`<span class="tag wa">${S.applied[i]}</span>`:`<button class="btn" data-ap="${i}">Ứng tuyển ngay</button>`}<button class="btn o" data-sv="${i}">${S.saved[i]?'Đã lưu công việc':'Lưu công việc'}</button><span class="mu">Tìm công việc phù hợp với thế mạnh của bạn.</span></div></section><div class="detail-layout"><section class="card job-description"><h2>Chi tiết công việc</h2><p class="mu">Cơ hội phát triển cùng đội ngũ ${escapeHTML(j.c)} tại ${j.l}.</p><h3>Yêu cầu kỹ năng</h3><div>${tags(j.k)}</div><h3>Kinh nghiệm</h3><p>Từ ${j.y} năm kinh nghiệm với các kỹ năng liên quan đến vị trí tuyển dụng.</p><h3>Quyền lợi dành cho bạn</h3><ul><li>Thưởng theo hiệu suất công việc.</li><li>Bảo hiểm sức khỏe và các chế độ phúc lợi.</li><li>Làm việc linh hoạt, cơ hội đào tạo nâng cao.</li></ul>${mapBox(j)}</section><aside><section class="card company-summary">${companyLogo(j.c)}<h2>${j.c}</h2><p class="mu">Doanh nghiệp trong danh sách tuyển dụng mẫu của JobConnect.</p><div class="company-fact">${icon('pin',18)} ${j.l}</div><div class="company-fact">${icon('code',18)} ${escapeHTML(j.k[0])}</div><button class="btn o full-width" data-company="${escapeHTML(j.c)}">Xem các vị trí đang tuyển</button></section><section class="card application-tip">${icon('file',28)}<h3>Hồ sơ tốt, cơ hội tốt hơn</h3><p class="mu">Kiểm tra CV và cập nhật kỹ năng trước khi ứng tuyển.</p><a class="text-link" href="ho-so-ung-vien.html">Xem hồ sơ của tôi</a></section></aside></div>`;
}

function render(){const PUB=['home','jobs','login'];let h=location.hash.slice(1)||'home';const m=h.match(/^job-(\d+)$/);if(!S.user){S.role='cand';if(!m&&!PUB.includes(h))h='login'}else if(h=='login'||(!m&&!NAV[S.role].some(n=>n[0]==h)))h=NAV[S.role][0][0];
$('nav').innerHTML=navigation(h);
$('au').innerHTML=accountControls(h);
$('app').innerHTML='<p class="notice">Bản giao diện demo: công việc, hồ sơ và số liệu chỉ để minh họa.</p>'+(m?jobDetail(+m[1]):V[h]());const cb=$('cb');if(cb)cb.scrollTop=1e5}
function runAI(){S.run=true;S.ran=false;render();setTimeout(()=>{S.run=false;S.ran=true;S.open=results()[0]?.i??-1;render()},1300)}
function send(t){t=t||$('ci').value.trim();if(!t)return;S.chat.push({u:1,t},{u:0,t:reply(t)});render();$('ci')?.focus()}
document.addEventListener('click',e=>{const t=e.target.closest('button,a')||e.target,d=t.dataset||{};
if(d.r){S.role=d.r;location.hash='#'+NAV[S.role][0][0];render()}
if(d.sv!=null){S.saved[d.sv]=!S.saved[d.sv];render()}
if(d.ap!=null){if(!S.user){location.hash='#login';return}S.applied[d.ap]='Đã nộp';lg('Ứng tuyển '+J[d.ap].t);render()}
if(d.sk){const a=S.cr.sk,i=a.indexOf(d.sk);i<0?a.push(d.sk):a.splice(i,1);S.ran&&(S.ran=true);render()}
if(t.id=='run')runAI();if(t.id=='cs')send();if(d.q)send(d.q);
if(t.closest('[data-add]')&&RES.length){C.push(RES.shift());render()}
if(d.a){S.st[d.i]=d.a;render()}
const rw=t.closest('[data-o]');if(rw&&!t.closest('.det')&&!d.a){S.open=S.open==rw.dataset.o?-1:+rw.dataset.o;render()}});
document.addEventListener('input',e=>{const t=e.target;
if(t.id=='q'||t.id=='loc'){S.q=$('q').value;S.loc=$('loc').value;$('jl')?($('jl').innerHTML=jl()):0}
if(t.id=='ry')$('vy').textContent=t.value+' năm';if(t.id=='rw')$('vw').textContent=t.value+'/'+(100-t.value);if(t.id=='rt')$('vt').textContent=t.value});
document.addEventListener('change',e=>{const t=e.target;
if(t.id=='ry'){S.cr.y=+t.value;render()}if(t.id=='rw'){S.cr.w=+t.value;render()}if(t.id=='rt'){S.cr.th=+t.value;render()}
if(t.id=='cj'){S.cr.job=+t.value;S.cr.sk=J[t.value].k.slice();S.cr.y=J[t.value].y;render()}});
document.addEventListener('keydown',e=>{
 if(e.key==='Escape'){const menu=document.querySelector('.candidate-settings[open],.notification-menu[open]');if(menu){menu.open=false;menu.querySelector('summary').focus()}}
 if(e.key=='Enter'&&e.target.id=='ci')send()
});

document.addEventListener('click',e=>{const t=e.target.closest('button,a')||e.target,d=t.dataset||{};
document.querySelectorAll('.candidate-settings[open],.notification-menu[open]').forEach(menu=>{if(!menu.contains(e.target))menu.open=false;});
if('notificationClose' in d)t.closest('details').open=false;
if(d.notificationFilter){S.notificationFilter=d.notificationFilter==='read'?'read':'unread';$('au').innerHTML=accountControls(location.hash.slice(1)||'home');const menu=$('au').querySelector('.notification-menu');menu.open=true;menu.querySelector('[data-notification-filter="'+S.notificationFilter+'"]').focus();}
if(d.notificationId!=null){S.notificationRead??={};S.notificationRead[d.notificationId]=true;$('au').innerHTML=accountControls(location.hash.slice(1)||'home');}
if(d.am){S.am=d.am;S.err='';if(d.am=='reg'&&S.lr=='adm')S.lr='cand';render()}
if(d.lr){const ids=['le','lp','lu','lq'],v=ids.map(i=>$(i)&&$(i).value);S.lr=d.lr;render();ids.forEach((i,k)=>{if($(i)&&v[k])$(i).value=v[k]});document.querySelector('.role-option.on')?.focus()}
if(t.id=='demo'){S.err='';S.role=S.lr;S.user={email:S.lr+'@demo.jobconnect.vn',name:S.prof[S.role][0]};lg('Đăng nhập (demo)');location.hash='#'+NAV[S.role][0][0];render();toast('Đã vào tài khoản demo: '+ROLE[S.role])}
if(t.id=='lo'){lg('Đăng xuất');S.user=null;S.role='cand';S.am='login';location.hash='#home';render();toast('Đã đăng xuất')}
if(t.id=='sp'){document.querySelectorAll('[data-pf]').forEach(x=>S.prof[S.role][+x.dataset.pf]=x.value);S.user.name=S.prof[S.role][0];lg('Cập nhật hồ sơ');render();toast('Đã lưu thay đổi')}
if(t.id=='pw'){const b=$('p1').value;if(!$('p0').value||b.length<6)toast('Cần nhập mật khẩu cũ và mật khẩu mới ≥ 6 ký tự');else{$('p0').value=$('p1').value='';toast('Đã đổi mật khẩu')}}
if(t.id=='cu'){S.cvs.push({n:'CV_moi_'+(S.cvs.length+1)+'.pdf',d:0});render()}
if(d.cd!=null){S.cvs.forEach((c,i)=>c.d=i==d.cd?1:0);render()}
if(d.cx!=null){S.cvs.splice(+d.cx,1);if(S.cvs.length&&!S.cvs.some(c=>c.d))S.cvs[0].d=1;render()}
if(t.id=='cs2'||d.q2){const q=d.q2||$('ci2').value.trim();if(q){S.ch2.push({u:1,t:q},{u:0,t:reply2(q)});render();$('ci2')&&$('ci2').focus()}}
if(t.id=='si'){const dt=$('id').value;if(!dt)$('ie').textContent='Vui lòng chọn thời gian.';else if(S.iv.some(x=>x.d==dt&&x.s!='Đã hủy'))$('ie').textContent='Trùng lịch phỏng vấn khác, hãy chọn giờ khác.';else{S.iv.push({n:$('ic').value,d:dt,f:$('if').value,s:'Chờ phản hồi'});lg('Tạo lịch phỏng vấn '+$('ic').value);render();toast('Đã gửi lời mời phỏng vấn')}}
if(d.ix!=null){S.iv[d.ix].s='Đã hủy';render()}
if(d.ia!=null){S.iv[d.ia].s=d.v;render()}
if(d.lk!=null){const u=S.us[d.lk];u.l^=1;lg((u.l?'Khóa':'Mở khóa')+' tài khoản '+u.n);render()}
if(d.md!=null){const x=S.md[d.md];x.s=+d.v;lg((x.s==1?'Duyệt: ':'Từ chối: ')+x.n);render()}
if(d.rm){S.cat[d.rm].splice(+d.i,1);render()}
if(t.id=='ac'){const v=$('ni').value.trim(),k=$('nk').value;if(v&&!S.cat[k].includes(v)){S.cat[k].push(v);lg('Thêm danh mục '+v);render();toast('Đã thêm')}}
if(t.id=='ao'){S.ai.on^=1;render()}
if(t.id=='sa'){S.ai.th=+$('ar').value;S.ai.w=+$('am').value;lg('Cập nhật cấu hình AI');toast('Đã lưu cấu hình AI')}
if(t.id=='ex')toast('Đã xuất báo cáo (bản demo)')});
document.addEventListener('change',e=>{const t=e.target;if(t.dataset.ur!=null){S.us[t.dataset.ur].r=t.value;lg('Đổi vai trò '+S.us[t.dataset.ur].n+' → '+ROLE[t.value]);toast('Đã cập nhật phân quyền')}});
document.addEventListener('input',e=>{const t=e.target;if(t.id=='ar')$('at').textContent=t.value;if(t.id=='am')$('aw').textContent=t.value+'%'});
document.addEventListener('keydown',e=>{if(e.key!='Enter')return;if(e.target.id=='ci2')$('cs2').click()});
document.addEventListener('submit', event => {
// shortcut: recovery confirms locally only, connect an email API when real delivery is required.
if (event.target.matches('.recovery-form')) {
  event.preventDefault();
  if (!event.target.reportValidity()) return;
  event.target.hidden = true;
  $('recovery-status').hidden = false;
  $('recovery-status').focus();
  return;
}
if (!event.target.matches('.auth-fields')) return;
event.preventDefault();
const em=$('le').value.trim(),p=$('lp').value,r=S.am=='reg',nm=r?$('lu').value.trim():'';
if(!em.includes('@')||!em.includes('.'))S.err='Email không hợp lệ.';
else if(p.length<6)S.err='Mật khẩu tối thiểu 6 ký tự.';
else if(r&&!nm)S.err='Vui lòng nhập họ tên.';
else if(r&&p!=$('lq').value)S.err='Mật khẩu nhập lại không khớp.';
else{S.err='';S.role=S.lr;if(nm)S.prof[S.role][0]=nm;S.user={email:em,name:S.prof[S.role][0]};lg(r?'Đăng ký tài khoản':'Đăng nhập');location.hash='#'+NAV[S.role][0][0];render();toast('Xin chào, '+S.user.name);return}
render();$('le').value=em;
$('app').querySelector('.fe').focus();
});

document.addEventListener('click', event => {
  const toggle = event.target.closest('.auth-visibility');
  if (!toggle) return;
  const password = $(toggle.getAttribute('aria-controls'));
  const visible = password.type === 'password';
  password.type = visible ? 'text' : 'password';
  toggle.setAttribute('aria-pressed', String(visible));
});



/* ===== JobBot: chatbot nổi, kéo thả được ===== */
(function(){
const st=document.createElement('style');st.textContent=`
#botw{position:fixed;z-index:30;touch-action:none}
#bh{width:62px;height:62px;cursor:grab;filter:drop-shadow(0 8px 14px rgba(20,92,67,.2));user-select:none;-webkit-user-select:none;touch-action:none;outline:none}
#bh svg{display:block;animation:bob 3s ease-in-out infinite;transition:transform .15s}
#botw.drag #bh{cursor:grabbing}#botw.drag #bh svg{animation:none;transform:scale(1.1) rotate(-8deg)}
@keyframes bob{50%{transform:translateY(-5px)}}
.eye{transform-box:fill-box;transform-origin:center;animation:blink 4s infinite}@keyframes blink{0%,94%,100%{transform:scaleY(1)}97%{transform:scaleY(.1)}}
.bpn{position:absolute;background:var(--sf);border:1px solid var(--bd);border-radius:18px;box-shadow:0 16px 48px rgba(0,0,0,.28);display:flex;flex-direction:column;overflow:hidden;cursor:default}
.bph{background:linear-gradient(135deg,#145c43,#26986a);color:#fff;padding:11px 14px;display:flex;justify-content:space-between;align-items:center}
.bms{flex:1;overflow-y:auto;padding:12px;display:flex;flex-direction:column;gap:8px;min-height:140px}
.bf{padding:8px 10px 10px;border-top:1px solid var(--bd)}
.tip{position:absolute;bottom:70px;right:0;background:var(--sf);color:var(--tx);border:1px solid var(--bd);border-radius:12px;padding:6px 12px;font-size:13px;white-space:nowrap;box-shadow:var(--sh)}`;
document.head.appendChild(st);
const bot=document.createElement('div');bot.id='botw';document.body.appendChild(bot);
S.bo=0;S.hint=0;S.bms={};S.bp=null;
const esc=s=>s.replace(/[&<>]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;'}[c]));
const bkey=()=>S.user?S.role:'guest';
const BCH={cand:['Gợi ý việc phù hợp','Việc lương cao nhất','Kỹ năng nên học thêm'],emp:['Top 3','Ai thiếu Docker','Tóm tắt'],adm:[],guest:[]};
const BGO={emp:['screen','Mở trang Lọc CV'],guest:['login','Đăng nhập']};
const BSUB={cand:'Gợi ý việc làm theo hồ sơ của bạn',emp:'Hỗ trợ lọc & so sánh CV',adm:'Trợ lý hệ thống',guest:'Trợ lý tuyển dụng'};
const BHI={cand:'Chào bạn! Mình là JobBot 🤖. Mình dựa vào kỹ năng trong hồ sơ của bạn để gợi ý việc làm phù hợp. Bạn muốn bắt đầu từ đâu?',emp:'Xin chào! Mình giúp bạn lọc và so sánh CV. Hãy chạy “So khớp tiêu chí mẫu” ở trang Lọc CV, rồi hỏi mình: “top 3”, “ai thiếu Docker”, “tóm tắt”.',adm:'Xin chào quản trị viên! Mình hỗ trợ ứng viên và nhà tuyển dụng. Bạn có thể xem Báo cáo và Nhật ký ở thanh menu.',guest:'Xin chào! Mình là JobBot 🤖. Đăng nhập (hoặc dùng tài khoản demo) để mình gợi ý việc làm hoặc hỗ trợ lọc CV nhé!'};
const bmsgs=()=>{const k=bkey();return S.bms[k]||(S.bms[k]=[{u:0,t:BHI[k]}])};
function bpos(){if(!S.bp){const compactAuth=document.body.classList.contains('auth-page')&&innerWidth<=650;S.bp={x:innerWidth-(compactAuth?70:84),y:innerHeight-(compactAuth?70:110)}}S.bp.x=Math.max(8,Math.min(innerWidth-70,S.bp.x));S.bp.y=Math.max(8,Math.min(innerHeight-70,S.bp.y));return S.bp}
function posPanel(){const pn=$('bpn');if(!pn)return;const p=bpos(),pw=Math.min(340,innerWidth-24),ph=Math.min(440,innerHeight-100);
const below=p.y+70+ph<=innerHeight-8||p.y<innerHeight/2;
let x0=p.x<innerWidth/2?p.x:p.x+62-pw;x0=Math.max(12,Math.min(innerWidth-pw-12,x0));
pn.style.width=pw+'px';pn.style.height=ph+'px';pn.style.left=(x0-p.x)+'px';pn.style.top=below?'70px':'auto';pn.style.bottom=below?'auto':'70px'}
const SVG=`<svg viewBox='0 0 64 64' width='62' height='62' aria-hidden='true'><defs><linearGradient id='bgr' x1='0' y1='0' x2='1' y2='1'><stop offset='0' stop-color='#17895f'/><stop offset='1' stop-color='#43b481'/></linearGradient></defs><line x1='32' y1='5' x2='32' y2='14' stroke='#fff' stroke-width='3' stroke-linecap='round'/><circle cx='32' cy='5' r='4' fill='#fbbf24'/><rect x='3' y='25' width='7' height='14' rx='3.5' fill='#145c43'/><rect x='54' y='25' width='7' height='14' rx='3.5' fill='#145c43'/><rect x='9' y='13' width='46' height='41' rx='17' fill='url(#bgr)' stroke='#fff' stroke-opacity='.7' stroke-width='1.5'/><rect x='15' y='21' width='34' height='25' rx='11' fill='#0f1330'/><ellipse class='eye' cx='25' cy='33' rx='4' ry='5' fill='#67e8f9'/><ellipse class='eye' cx='39' cy='33' rx='4' ry='5' fill='#67e8f9'/><path d='M27 41q5 4 10 0' stroke='#67e8f9' stroke-width='2.4' fill='none' stroke-linecap='round'/><circle cx='19' cy='40' r='2.2' fill='#f9a8d4' opacity='.8'/><circle cx='45' cy='40' r='2.2' fill='#f9a8d4' opacity='.8'/></svg>`;
function botUpdate(){const p=bpos(),k=bkey(),v=$('bi')?$('bi').value:'';bot.style.left=p.x+'px';bot.style.top=p.y+'px';
const go=BGO[k];
bot.innerHTML=(S.bo?`<div class='bpn' id='bpn'><div class='bph'><div><b>JobBot</b><div style='font-size:11px;opacity:.9'>${BSUB[k]}</div></div><button id='bx' aria-label='Đóng' style='background:none;border:0;color:#fff;font-size:22px;cursor:pointer;line-height:1'>×</button></div><div class='bms' id='bms'>${bmsgs().map(m=>`<div class='m${m.u?' u':''}'>${esc(m.t)}</div>`).join('')}</div><div class='bf'><div>${BCH[k].map(x=>`<button class='chip' data-bq='${x}'>${x}</button>`).join('')}${go?`<button class='chip' data-bgo='${go[0]}'>${go[1]}</button>`:''}</div><div class='row'><input id='bi' placeholder='Nhập câu hỏi…'><button class='btn s' id='bs'>Gửi</button></div></div></div>`:S.hint?`<div class='tip'>Cần mình giúp gì? 👋</div>`:'')+`<div id='bh' role='button' tabindex='0' aria-label='Mở trợ lý AI JobBot'>${SVG}</div>`;
if(S.bo){$('bi').value=v;$('bms').scrollTop=1e5}posPanel()}
function breply(q,k){if(k=='cand')return reply2(q);if(k=='emp')return reply(q);return BHI[k]}
function bsend(t){t=(t||'').trim();if(!t)return;const k=bkey(),ms=bmsgs(),ty={u:0,t:'…'};ms.push({u:1,t},ty);botUpdate();$('bi')&&$('bi').focus();
setTimeout(()=>{ty.t=breply(t,k);botUpdate();$('bi')&&$('bi').focus()},600)}
let dr=null;
bot.addEventListener('pointerdown',e=>{const h=e.target.closest('#bh');if(!h)return;const p=bpos();dr={sx:e.clientX,sy:e.clientY,ox:p.x,oy:p.y,m:0};try{h.setPointerCapture(e.pointerId)}catch(_){}});
bot.addEventListener('pointermove',e=>{if(!dr)return;const dx=e.clientX-dr.sx,dy=e.clientY-dr.sy;
if(!dr.m&&Math.hypot(dx,dy)>5){dr.m=1;bot.classList.add('drag')}
if(dr.m){S.bp={x:dr.ox+dx,y:dr.oy+dy};const p=bpos();bot.style.left=p.x+'px';bot.style.top=p.y+'px';posPanel()}});
const endDrag=e=>{if(!dr)return;const m=dr.m;dr=null;bot.classList.remove('drag');if(!m&&e.type=='pointerup'){S.bo=!S.bo;S.hint=0;botUpdate();$('bi')&&$('bi').focus()}};
bot.addEventListener('pointerup',endDrag);bot.addEventListener('pointercancel',endDrag);
bot.addEventListener('click',e=>{const t=e.target.closest('button,a')||e.target,d=t.dataset||{};
if(t.id=='bx'){S.bo=0;botUpdate()}
if(t.id=='bs')bsend($('bi').value);
if(d.bq)bsend(d.bq);
if(d.bgo){location.hash='#'+d.bgo;render()}});
bot.addEventListener('keydown',e=>{if(e.key=='Enter'&&e.target.id=='bi')bsend(e.target.value);if((e.key=='Enter'||e.key==' ')&&e.target.id=='bh'){e.preventDefault();S.bo=!S.bo;S.hint=0;botUpdate();$('bi')&&$('bi').focus()}});
addEventListener('resize',()=>botUpdate());
setTimeout(()=>{S.hint=0;if(!S.bo)botUpdate()},7000);
const r0=render;render=function(){r0();botUpdate()};
})();
