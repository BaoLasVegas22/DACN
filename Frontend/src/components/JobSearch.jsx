'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useQuery } from '@tanstack/react-query';
import { AuthApiError } from '../auth-api';
import { getJobFilters, getJobs, jobSearchHref, readJobSearch } from '../jobs-api';
import { useJobBookmarks } from '../use-job-bookmarks';
import { RecruitmentHeader, RecruitmentFooter } from './RecruitmentLayout';
import { JobSearchForm } from './JobSearchForm';
import { JobCard } from './JobCard';
import { JobDetailDialog } from './JobDetailDialog';
import { Icon } from './Icon';
import {LEVELS,WORK_MODES} from '../recruitment-api';

const experienceLabels = { none:'Không yêu cầu kinh nghiệm', junior: 'Dưới 2 năm', mid: 'Từ 2 đến 3 năm', senior: 'Từ 4 năm' };

export function JobSearch({ search = {} }) {
  const router = useRouter();
  const filters = readJobSearch(search);
  const metadata = useQuery({ queryKey: ['jobs', 'filters'], queryFn: getJobFilters, retry: false, staleTime: 30000, networkMode: 'always' });
  const results = useQuery({ queryKey: ['jobs', 'search', filters], queryFn: () => getJobs(filters), retry: false, networkMode: 'always' });
  const { session, bookmarks, notice, setNotice, toggleSaved, saving } = useJobBookmarks();
  const detailId = typeof search.job === 'string' ? Number(search.job) : 0;
  const locations = [...new Set([...(metadata.data?.locations || []), ...(filters.location ? [filters.location] : [])])];
  const filtered = Boolean(filters.q || filters.location || filters.company || filters.experience || filters.category || filters.level || filters.workMode || filters.employmentType || filters.salaryMin!=null || filters.salaryMax!=null);

  function updateFilters(values, page = 0) {
    setNotice(null);
    try {
      router.push(jobSearchHref({ ...filters, ...values, page }), { scroll: false });
    } catch {
      setNotice('Vui lòng kiểm tra lại từ khóa và bộ lọc tìm kiếm.');
    }
  }

  function resetFilters() {
    setNotice(null);
    router.push('/tim-viec-lam', { scroll: false });
  }

  function openJob(id) {
    const href = new URL(jobSearchHref(filters), 'http://localhost');
    href.searchParams.set('job', String(id));
    router.push(`${href.pathname}${href.search}`, { scroll: false });
  }

  function closeJob() {
    router.replace(jobSearchHref(filters), { scroll: false });
  }

  return <div className="home-page jobs-page">
    <a className="skip-link" href="#ket-qua">Đến kết quả tìm việc</a>
    <RecruitmentHeader session={session} active="jobs" />
    <main>
      <section className="jobs-intro">
        <div className="container">
          <span className="eyebrow">CƠ HỘI NGHỀ NGHIỆP</span>
          <h1>Tìm công việc khiến bạn muốn bắt đầu.</h1>
          <p>Khám phá những vị trí phù hợp với kỹ năng và mong muốn của bạn.</p>
          <JobSearchForm key={`${filters.q}-${filters.location}`} filters={filters} locations={locations} onSearch={updateFilters} />
        </div>
      </section>
      <div className="container jobs-content">
        {session.isError && <p className="feedback feedback-error" role="alert">Chưa thể kiểm tra phiên đăng nhập. <Link href="/dang-nhap">Kiểm tra tài khoản</Link></p>}
        <div className="jobs-layout">
          <aside className="jobs-sidebar">
            <details className="jobs-filters" open>
              <summary><Icon name="sliders" size={20} /><span>Bộ lọc tìm kiếm</span></summary>
              <div className="jobs-filter-body">
                <div className="jobs-reset"><button className="home-text-button" type="button" onClick={resetFilters}>Đặt lại</button></div>
                {[
                  ['category','Ngành nghề',(metadata.data?.categories||[]).map(c=>[c.code,c.name])],
                  ['level','Cấp bậc',Object.entries(LEVELS)],
                  ['workMode','Nơi làm việc',Object.entries(WORK_MODES)],
                  ['employmentType','Loại công việc',['Toàn thời gian','Bán thời gian','Thực tập','Thời vụ','Hợp đồng'].map(v=>[v,v])]
                ].map(([name,label,options])=><div className="jobs-filter-block" key={name}><label htmlFor={'filter-'+name}>{label}</label><select id={'filter-'+name} className="jobs-select" value={filters[name]||''} onChange={e=>updateFilters({[name]:e.target.value})}><option value="">Tất cả</option>{options.map(([id,title])=><option key={id} value={id}>{title}</option>)}</select></div>)}
                <form className="jobs-filter-block" key={`${filters.salaryMin}-${filters.salaryMax}`} onSubmit={e=>{e.preventDefault();const data=new FormData(e.currentTarget);updateFilters({salaryMin:data.get('salaryMin')?Number(data.get('salaryMin')):undefined,salaryMax:data.get('salaryMax')?Number(data.get('salaryMax')):undefined});}}><h2>Mức lương (VND/tháng)</h2><label htmlFor="salary-min">Từ</label><input id="salary-min" name="salaryMin" className="jobs-select" type="number" min="0" max="10000000000" step="100000" defaultValue={filters.salaryMin??''}/><label htmlFor="salary-max">Đến</label><input id="salary-max" name="salaryMax" className="jobs-select" type="number" min="0" max="10000000000" step="100000" defaultValue={filters.salaryMax??''}/><button className="home-text-button" type="submit">Áp dụng mức lương</button></form>
                <div className="jobs-filter-block">
                  <label htmlFor="filter-experience">Kinh nghiệm yêu cầu</label>
                  <select className="jobs-select" id="filter-experience" value={filters.experience} onChange={event => updateFilters({ experience: event.target.value })}>
                    <option value="">Tất cả kinh nghiệm</option>
                    {Object.entries(experienceLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                  </select>
                </div>
                <section className="jobs-filter-block" aria-labelledby="locations-title">
                  <h2 id="locations-title">Địa điểm làm việc</h2>
                  {metadata.isPending ? <p role="status">Đang tải địa điểm…</p> : locations.length ? <div className="jobs-location-options">
                    {locations.map(city => <button type="button" key={city} className={`jobs-location-option${filters.location === city ? ' selected' : ''}`}
                      aria-pressed={filters.location === city} onClick={() => updateFilters({ location: filters.location === city ? '' : city })}>
                      <span aria-hidden="true">{filters.location === city && <Icon name="check" size={13} />}</span>{city}
                    </button>)}
                  </div> : !metadata.isError && <p>Chưa có địa điểm đang tuyển.</p>}
                </section>
                <section className="jobs-filter-block" aria-labelledby="skills-title">
                  <h2 id="skills-title">Kỹ năng</h2>
                  {metadata.isPending ? <p role="status">Đang tải kỹ năng…</p> : metadata.data?.skills.length ? <div className="jobs-skill-options">
                    {metadata.data.skills.map(skill => <button type="button" key={skill} className={filters.q === skill ? 'selected' : ''}
                      aria-pressed={filters.q === skill} onClick={() => updateFilters({ q: filters.q === skill ? '' : skill })}>{skill}</button>)}
                  </div> : !metadata.isError && <p>Kỹ năng sẽ được cập nhật khi có việc làm mới.</p>}
                </section>
                {metadata.isError && <div className="jobs-metadata-error" role="alert"><p>Chưa thể tải các lựa chọn bộ lọc.</p>
                  <button className="home-text-button" type="button" onClick={() => metadata.refetch()}>Thử lại bộ lọc</button></div>}
                <div className="jobs-filter-tip"><Icon name="sparkle" size={26} /><h2>Sẵn sàng cho cơ hội mới</h2>
                  <p>{session.data ? 'Khám phá và lưu những công việc bạn quan tâm.' : 'Tạo tài khoản để lưu những công việc bạn quan tâm.'}</p>
                  <Link className="button home-outline" href={session.data ? '/dang-nhap' : '/dang-ky'}>{session.data ? 'Xem tài khoản' : 'Tạo tài khoản miễn phí'}</Link>
                </div>
              </div>
            </details>
          </aside>
          <section className="jobs-results" id="ket-qua" aria-labelledby="results-title" aria-busy={results.isFetching}>
            <div className="jobs-toolbar">
              <h2 id="results-title" aria-live="polite">{results.data ? <><strong>{results.data.totalElements.toLocaleString('vi-VN')}</strong> việc làm phù hợp</> : results.isPending ? 'Đang tìm việc làm…' : 'Kết quả tìm việc'}</h2>
              <div className="jobs-sort"><label htmlFor="job-sort">Sắp xếp:</label><select className="jobs-select" id="job-sort" value={filters.sort} onChange={event => updateFilters({ sort: event.target.value })}>
                <option value="newest">Mới nhất</option><option value="salary">Mức lương cao</option>
              </select></div>
            </div>
            {filtered && <div className="jobs-active-filters" aria-label="Bộ lọc đang áp dụng">
              {['category','level','workMode','employmentType','salaryMin','salaryMax'].filter(key=>filters[key]!==undefined&&filters[key]!=='').map(key=><button type="button" key={key} onClick={()=>updateFilters({[key]:undefined})}>{key==='category'?(metadata.data?.categories?.find(c=>c.code===filters[key])?.name||filters[key]):key==='level'?LEVELS[filters[key]]:key==='workMode'?WORK_MODES[filters[key]]:key.startsWith('salary')?`${key==='salaryMin'?'Từ':'Đến'} ${Number(filters[key]).toLocaleString('vi-VN')}đ`:filters[key]}<Icon name="close" size={14}/></button>)}
              {filters.q && <button type="button" onClick={() => updateFilters({ q: '' })}>Từ khóa: {filters.q}<Icon name="close" size={14} /></button>}
              {filters.location && <button type="button" onClick={() => updateFilters({ location: '' })}>{filters.location}<Icon name="close" size={14} /></button>}
              {filters.experience && <button type="button" onClick={() => updateFilters({ experience: '' })}>{experienceLabels[filters.experience] || 'Kinh nghiệm đã chọn'}<Icon name="close" size={14} /></button>}
              {filters.company && <button type="button" onClick={() => updateFilters({ company: undefined })}>{results.data?.items[0]?.company.name || 'Doanh nghiệp đã chọn'}<Icon name="close" size={14} /></button>}
            </div>}
            <div aria-live="polite" aria-atomic="true">{notice && <p className="feedback feedback-info">{notice}</p>}</div>
            {bookmarks.isError && <p className="feedback feedback-error">Chưa thể tải việc làm đã lưu. <button className="home-text-button" onClick={() => bookmarks.refetch()}>Thử lại</button></p>}
            {results.isPending ? <div className="home-empty" role="status">Đang tải các cơ hội dành cho bạn…</div>
              : results.isError ? <div className="home-empty home-error" role="alert"><Icon name="info" size={30} /><h3>Chưa thể tải việc làm</h3>
                <p>{results.error instanceof AuthApiError ? results.error.message : 'Vui lòng kiểm tra kết nối và thử lại.'}</p>
                <button className="button home-outline" type="button" onClick={() => results.refetch()}>Thử lại</button>
                <button className="home-text-button" type="button" onClick={resetFilters}>Đặt lại bộ lọc</button>
              </div> : results.data.items.length ? <div className="home-job-grid">{results.data.items.map(job => <JobCard key={job.id} job={job}
                saved={Boolean(bookmarks.data?.includes(job.id))} disabled={saving || session.isPending} onSave={toggleSaved} onOpen={openJob} />)}</div>
                : <div className="home-empty"><span className="home-empty-icon"><Icon name="briefcase" size={32} /></span>
                  <h3>{filtered ? 'Chưa tìm thấy việc làm phù hợp' : 'Chưa có việc làm đang tuyển'}</h3>
                  <p>{filtered ? 'Thử thay đổi từ khóa hoặc bộ lọc để tìm thêm cơ hội.' : 'Những cơ hội mới sẽ được cập nhật tại đây. Hãy quay lại để khám phá công việc phù hợp.'}</p>
                  {filtered ? <button className="button home-outline" type="button" onClick={resetFilters}>Xóa bộ lọc</button>
                    : !session.data && <Link className="button home-outline" href="/dang-ky">Tạo tài khoản miễn phí</Link>}
                </div>}
            {results.data?.totalElements > 0 && filters.page >= results.data.totalPages && <p>
              <button className="button home-outline" type="button" onClick={() => updateFilters({})}>Về trang kết quả đầu tiên</button>
            </p>}
            {results.data?.totalPages > 1 && filters.page < results.data.totalPages && <nav className="home-pagination" aria-label="Phân trang việc làm">
              <button className="button home-outline" type="button" disabled={filters.page === 0} onClick={() => updateFilters({}, filters.page - 1)}>Trang trước</button>
              <span>Trang {filters.page + 1} / {results.data.totalPages}</span>
              <button className="button home-outline" type="button" disabled={filters.page + 1 >= results.data.totalPages} onClick={() => updateFilters({}, filters.page + 1)}>Trang sau</button>
            </nav>}
          </section>
        </div>
      </div>
    </main>
    <RecruitmentFooter />
    {Number.isSafeInteger(detailId) && detailId > 0 && <JobDetailDialog key={detailId} id={detailId} onClose={closeJob}
      onSave={toggleSaved} saved={Boolean(bookmarks.data?.includes(detailId))} saving={saving} />}
  </div>;
}
