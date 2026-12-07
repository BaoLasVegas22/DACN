/* File navigation for the individual HTML mockups. All accounts are demo accounts. */
const MOCKUP_FILES = {
  home: 'trang-chu.html', jobs: 'tim-viec-lam.html',
  login: 'dang-nhap.html', register: 'dang-ky.html',
  apps: 'don-ung-tuyen.html', ai: 'goi-y-viec-lam.html', cv: 'tao-cv.html',
  dash: 'tong-quan-tuyen-dung.html', screen: 'loc-cv-bang-ai.html',
  interview: 'lich-phong-van.html', post: 'dang-tin-tuyen-dung.html',
  users: 'quan-ly-nguoi-dung.html', moderate: 'kiem-duyet.html',
  catalog: 'danh-muc.html', reports: 'bao-cao-thong-ke.html',
  aicfg: 'cau-hinh-ai.html', logs: 'nhat-ky-he-thong.html'
};
const MOCKUP_STATE_KEY = 'jobconnect-mockups-v1';
const MOCKUP_STATE_FIELDS = [
  'role', 'user', 'am', 'lr', 'q', 'loc', 'exp', 'sort', 'saved', 'applied', 'cr',
  'ran', 'open', 'st', 'chat', 'prof', 'cvs', 'iv', 'ch2', 'us',
  'md', 'cat', 'lg', 'ai', 'cv', 'notificationRead'
];

function mockupFile(route, role = S.role) {
  const job = route.match(/^job-(\d+)$/);
  if (job) return 'chi-tiet-viec-lam.html?id=' + job[1];
  if (route === 'profile') {
    return role === 'emp' ? 'ho-so-cong-ty.html' : 'ho-so-ung-vien.html';
  }
  return MOCKUP_FILES[route];
}

function saveMockupState() {
  try {
    const state = Object.fromEntries(MOCKUP_STATE_FIELDS.map(key => [key, S[key]]));
    sessionStorage.setItem(MOCKUP_STATE_KEY, JSON.stringify({ state, jobs: J, candidates: C, resumes: RES }));
  } catch (error) {
    // Direct file previews may disable storage. In-page interactions still work.
    console.warn('Không thể lưu phiên mockup:', error.message);
  }
}

try {
  const saved = JSON.parse(sessionStorage.getItem(MOCKUP_STATE_KEY) || 'null');
  if (saved && saved.state && Array.isArray(saved.jobs) && saved.jobs.length) {
    for (const key of MOCKUP_STATE_FIELDS) {
      if (Object.hasOwn(saved.state, key)) S[key] = saved.state[key];
    }
    J.splice(0, J.length, ...saved.jobs);
    if (Array.isArray(saved.candidates)) C.splice(0, C.length, ...saved.candidates);
    if (Array.isArray(saved.resumes)) RES.splice(0, RES.length, ...saved.resumes);
  }
} catch (error) {
  console.warn('Không thể khôi phục phiên mockup:', error.message);
}

// Each protected mockup opens immediately in its corresponding demo role.
const mockupPage = document.body.dataset.page;
const mockupRole = document.body.dataset.role || 'cand';
S.role = mockupRole;
S.run = false;
S.err = '';
if (document.body.dataset.auth === 'demo') {
  S.user = { name: S.prof[mockupRole][0], email: mockupRole + '@demo.jobconnect.vn' };
} else if (mockupPage === 'login' || S.user?.email?.startsWith(mockupRole + '@') === false) {
  S.user = null;
}
if (mockupPage === 'login') {
  S.user = null;
  S.am = document.body.dataset.mode || 'login';
  if (S.am === 'reg' && S.lr === 'adm') S.lr = 'cand';
}
if (mockupPage === 'screen') {
  S.ran = true;
  S.open = results()[0]?.i ?? -1;
}
if (!NAV.cand.some(([route]) => route === 'ai')) NAV.cand.push(['ai', 'Gợi ý việc làm']);
let mockupRoute = mockupPage;
if (mockupPage === 'job') {
  const id = Number(new URLSearchParams(location.search).get('id') || 0);
  mockupRoute = 'job-' + (Number.isInteger(id) && id >= 0 && id < J.length ? id : 0);
}
if (!location.hash) history.replaceState(null, '', '#' + mockupRoute);

const renderOriginalMockup = render;
render = function () {
  renderOriginalMockup();
  document.querySelectorAll('a[href^="#"]').forEach(link => {
    let route = link.getAttribute('href').slice(1);
    if (route === 'login' && link.dataset.am === 'reg') route = 'register';
    const target = mockupFile(route);
    if (target) link.setAttribute('href', target);
  });
  if (mockupPage === 'login' && !document.getElementById('auth-switch')) {
    const switcher = document.createElement('p');
    switcher.id = 'auth-switch';
    switcher.className = 'auth-switch';
    const register = S.am === 'reg';
    switcher.append(register ? 'Đã có tài khoản? ' : 'Chưa có tài khoản? ');
    const link = document.createElement('a');
    link.href = register ? MOCKUP_FILES.login : MOCKUP_FILES.register;
    link.textContent = register ? 'Đăng nhập' : 'Đăng ký';
    switcher.append(link);
    document.getElementById('app').append(switcher);
  }
  if (mockupPage === 'post') {
    const button = document.querySelector('#app .btn');
    if (button) button.dataset.demoPost = 'true';
  }
  // Associate the original visual labels with their form controls.
  document.querySelectorAll('#app label').forEach((label, index) => {
    const field = label.nextElementSibling;
    if (field?.matches('input, select, textarea')) {
      field.id ||= 'mockup-field-' + index;
      label.htmlFor = field.id;
    }
  });
  document.querySelectorAll('input, select, textarea').forEach(field => {
    if (!field.labels?.length && !field.hasAttribute('aria-label')) {
      field.setAttribute('aria-label', field.placeholder || field.id || 'Lựa chọn');
    }
  });
  document.querySelectorAll('[data-sv]').forEach(button => {
    button.setAttribute('aria-label', S.saved[button.dataset.sv] ? 'Bỏ lưu việc làm' : 'Lưu việc làm');
  });
  const count = document.getElementById('job-count');
  if (count) count.textContent = filteredJobs().length;
  saveMockupState();
};

document.addEventListener('click', event => {
  const searchLink = event.target.closest('[data-search-term], [data-company]');
  if (searchLink) {
    event.preventDefault();
    S.q = searchLink.dataset.searchTerm || searchLink.dataset.company;
    saveMockupState();
    if (mockupPage === 'jobs') render();
    else location.assign(MOCKUP_FILES.jobs);
  }
  const place = event.target.closest('[data-location]');
  if (place) {
    S.loc = S.loc === place.dataset.location ? '' : place.dataset.location;
    render();
  }
  if (event.target.closest('[data-reset-search]')) {
    S.q = ''; S.loc = ''; S.exp = ''; S.sort = 'relevance';
    render();
  }
  const postSkill = event.target.closest('[data-post-skill]');
  if (postSkill) {
    const active = postSkill.classList.toggle('on');
    postSkill.setAttribute('aria-pressed', active);
  }
  // Category removal is an in-page action rather than a file navigation.
  if (event.target.closest('a[data-rm]')) event.preventDefault();
  if (event.target.closest('[data-demo-post]')) {
    const fields = document.querySelectorAll('#app input');
    const title = fields[0]?.value.trim();
    const salary = fields[1]?.value.trim();
    if (!title || !salary) {
      toast('Vui lòng nhập chức danh và mức lương.');
    } else {
      S.md.push({ k: 'Tin tuyển dụng', n: title + ' – ' + S.prof.emp[0], s: 0 });
      lg('Gửi duyệt tin tuyển dụng: ' + title);
      toast('Đã gửi tin chờ duyệt (bản demo).');
      fields[0].value = fields[1].value = '';
    }
  }
  saveMockupState();
});
document.addEventListener('input', event => {
  if (event.target.id === 'q' || event.target.id === 'loc') {
    const count = document.getElementById('job-count');
    if (count) count.textContent = filteredJobs().length;
    saveMockupState();
  }
});
document.addEventListener('change', event => {
  if (event.target.id === 'filter-experience') { S.exp = event.target.value; render(); }
  if (event.target.id === 'job-sort') { S.sort = event.target.value; render(); }
});
document.addEventListener('keydown', event => {
  if (event.key === 'Enter' && event.target.id === 'q') {
    event.preventDefault();
    saveMockupState();
    location.assign(MOCKUP_FILES.jobs);
  }
});
addEventListener('pagehide', saveMockupState);
addEventListener('hashchange', () => {
  const route = location.hash.slice(1);
  const target = mockupFile(route);
  if (target && target !== location.pathname.split('/').pop() + location.search) {
    saveMockupState();
    location.assign(target);
  } else {
    render();
  }
});
render();
