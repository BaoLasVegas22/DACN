'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useQuery } from '@tanstack/react-query';
import { AuthApiError } from '../auth-api';
import { getHome, getJobs, jobSearchHref } from '../jobs-api';
import { useJobBookmarks } from '../use-job-bookmarks';
import { RecruitmentHeader, RecruitmentFooter } from './RecruitmentLayout';
import { JobSearchForm } from './JobSearchForm';
import { CompanyLogo, JobCard } from './JobCard';
import { CareerIllustration } from './CareerIllustration';
import { Icon } from './Icon';
import { JobDetailDialog } from './JobDetailDialog';
import { CvAssistant } from './CvAssistant';

function RetryMessage({ error, onRetry }) {
  return <div className="home-empty home-error" role="alert"><Icon name="info" size={28} />
    <h3>Chưa thể tải dữ liệu</h3><p>{error instanceof AuthApiError ? error.message : 'Vui lòng kiểm tra kết nối và thử lại.'}</p>
    <button className="button demo-button" type="button" onClick={onRetry}>Thử lại</button>
  </div>;
}

export function Home({ search = {} }) {
  const router = useRouter();
  const params = new URLSearchParams();
  Object.entries(search).forEach(([name, value]) => { if (typeof value === 'string') params.set(name, value); });
  const filters = {
    q: params.get('q') || '', location: params.get('location') || '',
    company: params.has('company') ? Number(params.get('company')) : undefined,
    page: Number(params.get('page') || 0), size: 6,
  };
  const searching = ['q', 'location', 'company', 'page'].some(name => params.has(name));
  const detailId = Number(params.get('job'));
  const home = useQuery({ queryKey: ['home'], queryFn: getHome, retry: false, staleTime: 30000, networkMode: 'always' });
  const results = useQuery({ queryKey: ['jobs', 'search', filters], queryFn: () => getJobs(filters), enabled: searching,
    retry: false, networkMode: 'always' });
  const { session, bookmarks, notice, setNotice, toggleSaved, saving } = useJobBookmarks();
  const data = home.data;
  const listing = searching ? results : home;
  const jobs = searching ? results.data?.items : data?.featuredJobs;

  function searchJobs(values) {
    setNotice(null);
    try {
      router.push(jobSearchHref(values));
    } catch {
      setNotice('Vui lòng kiểm tra lại từ khóa và bộ lọc tìm kiếm.');
    }
  }

  function openJob(id) {
    const next = new URLSearchParams(params);
    next.set('job', String(id));
    router.push(`/?${next}`, { scroll: false });
  }

  function closeJob() {
    const next = new URLSearchParams(params);
    next.delete('job');
    router.replace(next.size ? `/?${next}` : '/', { scroll: false });
  }

  return <div className="home-page">
    <a className="skip-link" href="#noi-dung">Đến nội dung chính</a>
    <RecruitmentHeader session={session} active="home" />
    <main id="noi-dung">
      <section className="home-hero">
        <div className="container home-hero-inner">
          <div className="home-hero-copy">
            <span className="eyebrow">KHỞI ĐẦU HÀNH TRÌNH SỰ NGHIỆP</span>
            <h1>Công việc phù hợp.<br /><span>Tương lai rộng mở.</span></h1>
            <p>Kết nối với những doanh nghiệp hàng đầu và tìm cơ hội để bạn phát triển mỗi ngày.</p>
            <JobSearchForm key={`${filters.q}-${filters.location}-${filters.company || ''}`} filters={filters}
              locations={data?.locations || []} onSearch={searchJobs} />
            <div className="home-popular"><span>Tìm kiếm phổ biến:</span>{['Java', 'React', 'DevOps'].map(keyword =>
              <button key={keyword} type="button" onClick={() => searchJobs({ q: keyword })}>{keyword}</button>)}</div>
            <div className="home-proof"><span className="home-proof-icon"><Icon name="briefcase" size={23} /></span>
              {data ? <div><strong>{data.stats.jobCount.toLocaleString('vi-VN')} việc làm đang tuyển</strong>
                <span>Từ {data.stats.companyCount.toLocaleString('vi-VN')} doanh nghiệp</span></div>
                : <div><strong>Cơ hội mới, hành trình mới</strong><span>Cùng bạn tìm bước tiến tiếp theo</span></div>}
            </div>
          </div>
          <CareerIllustration home />
        </div>
      </section>
      <div className="container home-body">
        {session.isError && <p className="feedback feedback-error" role="alert">Chưa thể kiểm tra phiên đăng nhập. <Link href="/dang-nhap">Kiểm tra tài khoản</Link></p>}
        <section className="home-companies" id="doanh-nghiep" aria-labelledby="companies-title">
          <h2 id="companies-title">CÙNG NHỮNG DOANH NGHIỆP BẠN YÊU THÍCH</h2>
          {home.isPending ? <p role="status">Đang tải doanh nghiệp…</p> : home.isError ? <p>Chưa thể tải danh sách doanh nghiệp.</p>
            : data.companies.length ? <div className="home-company-list">{data.companies.map(company =>
              <button key={company.id} type="button" onClick={() => searchJobs({ company: company.id })} aria-label={`Xem việc làm tại ${company.name}`}>
                <CompanyLogo company={company} /><span>{company.name}</span>
              </button>)}</div> : <p>Doanh nghiệp đang tuyển sẽ xuất hiện tại đây khi có cơ hội mới.</p>}
        </section>
        <section className="home-section" id="viec-lam" aria-labelledby="jobs-title">
          <div className="home-section-heading"><div>
            <h2 id="jobs-title">{searching ? 'Kết quả tìm việc làm' : 'Cơ hội tốt, chờ bạn khám phá'}</h2>
            <p>{searching ? 'Khám phá công việc theo từ khóa và địa điểm bạn chọn.' : 'Tìm công việc tiếp theo tại những doanh nghiệp đang phát triển.'}</p>
          </div><Link className="button home-outline" href="/tim-viec-lam">Tất cả việc làm</Link></div>
          <div className="home-notice" aria-live="polite" aria-atomic="true">{notice && <p className="feedback feedback-info">{notice}</p>}</div>
          {bookmarks.isError && <p className="feedback feedback-error">Chưa thể tải việc làm đã lưu.
            <button className="home-text-button" type="button" onClick={() => bookmarks.refetch()}>Thử lại</button></p>}
          {listing.isPending ? <div className="home-empty" role="status">Đang tải việc làm…</div>
            : listing.isError ? <RetryMessage error={listing.error} onRetry={() => listing.refetch()} />
              : jobs?.length ? <>
                {searching && <p className="home-result-count" role="status">Tìm thấy {results.data.totalElements.toLocaleString('vi-VN')} việc làm</p>}
                <div className="home-job-grid">{jobs.map(job => <JobCard key={job.id} job={job}
                  saved={Boolean(bookmarks.data?.includes(job.id))} disabled={saving || session.isPending}
                  onSave={toggleSaved} onOpen={openJob} />)}</div>
              </> : <div className="home-empty"><span className="home-empty-icon"><Icon name="briefcase" size={32} /></span>
                <h3>{searching ? 'Chưa tìm thấy việc làm phù hợp' : 'Chưa có việc làm đang tuyển'}</h3>
                <p>{searching ? 'Thử thay đổi từ khóa hoặc địa điểm để tìm thêm cơ hội.' : 'Những cơ hội mới sẽ được cập nhật tại đây. Bạn có thể tạo tài khoản để sẵn sàng cho bước tiếp theo.'}</p>
                {searching ? <Link className="button home-outline" href="/tim-viec-lam">Xóa bộ lọc</Link>
                  : !session.data && <Link className="button home-outline" href="/dang-ky">Tạo tài khoản miễn phí</Link>}
              </div>}
          {searching && results.data && filters.page >= results.data.totalPages && results.data.totalElements > 0 &&
            <p><button className="button home-outline" type="button" onClick={() => searchJobs({ ...filters, page: 0 })}>Về trang kết quả đầu tiên</button></p>}
          {searching && results.data && filters.page < results.data.totalPages && results.data.totalPages > 1 && <nav className="home-pagination" aria-label="Phân trang việc làm">
            <button className="button home-outline" type="button" disabled={filters.page === 0} onClick={() => searchJobs({ ...filters, page: filters.page - 1 })}>Trang trước</button>
            <span>Trang {filters.page + 1} / {results.data.totalPages}</span>
            <button className="button home-outline" type="button" disabled={filters.page + 1 >= results.data.totalPages} onClick={() => searchJobs({ ...filters, page: filters.page + 1 })}>Trang sau</button>
          </nav>}
        </section>
        <section className="home-section" id="ky-nang" aria-labelledby="skills-title">
          <div className="home-section-heading"><div><h2 id="skills-title">Bắt đầu từ thế mạnh của bạn</h2><p>Khám phá cơ hội theo kỹ năng bạn quan tâm.</p></div></div>
          {home.isPending ? <p role="status">Đang tải nhóm kỹ năng…</p> : home.isError ? <p>Chưa thể tải nhóm kỹ năng.</p>
            : <div className="home-categories">{data.categories.map(category => <button className="home-category" type="button" key={category.keyword}
              onClick={() => searchJobs({ q: category.keyword })}>
              <span className="home-category-icon"><Icon name={category.icon} size={26} /></span>
              <strong>{category.name}</strong><span>{category.jobCount.toLocaleString('vi-VN')} vị trí phù hợp</span>
            </button>)}</div>}
        </section>
        <section className="home-career-banner">
          <div><span className="eyebrow">BƯỚC TIẾN TIẾP THEO CỦA BẠN</span><h2>Một hồ sơ tốt.<br />Ngàn cơ hội mới.</h2>
            <p>Để kỹ năng của bạn gặp đúng công việc và mở ra những hành trình mới.</p>
            <Link className="button" href={session.data ? '/dang-nhap' : '/dang-ky'}>{session.data ? 'Xem tài khoản của tôi' : 'Tạo tài khoản miễn phí'}</Link>
          </div><div className="home-banner-art" aria-hidden="true"><Icon name="file" size={110} /><span><Icon name="sparkle" size={50} /></span></div>
        </section>
      </div>
    </main>
    <RecruitmentFooter />
    <CvAssistant account={session.data} jobs={jobs || []} />
    {Number.isSafeInteger(detailId) && detailId > 0 && <JobDetailDialog key={detailId} id={detailId} onClose={closeJob}
      onSave={toggleSaved} saved={Boolean(bookmarks.data?.includes(detailId))} saving={saving} />}
  </div>;
}
