import Link from 'next/link';
import { Brand } from './Brand';
import { Icon } from './Icon';

export function RecruitmentHeader({ session, active = 'home' }) {
  return <header className="home-header">
    <div className="container home-header-inner">
      <Brand />
      <nav className="home-nav" aria-label="Điều hướng chính">
        <Link href="/" aria-current={active === 'home' ? 'page' : undefined}>Trang chủ</Link>
        <Link href="/tim-viec-lam" aria-current={active === 'jobs' ? 'page' : undefined}>Tìm việc làm</Link>
        <Link href="/goi-y-viec-lam" aria-current={active === 'recommendations' ? 'page' : undefined}>Gợi ý việc làm</Link>
        <Link href="/applications" aria-current={active === 'applications' ? 'page' : undefined}>Đơn ứng tuyển</Link>
        <Link href="/ho-so-ung-vien" aria-current={active === 'profile' ? 'page' : undefined}>Hồ sơ</Link>
        <Link href="/#doanh-nghiep">Doanh nghiệp</Link>
      </nav>
      <div className="home-account" aria-live="polite">
        {session.isPending ? <span>Đang kiểm tra phiên…</span> : session.data
          ? <Link className="home-account-name" href="/dang-nhap" title={session.data.fullName}><Icon name="user" size={18} />{session.data.fullName}</Link>
          : <><Link className="button home-outline" href="/dang-nhap">Đăng nhập</Link><Link className="button primary" href="/dang-ky">Đăng ký</Link></>}
      </div>
    </div>
  </header>;
}

export function RecruitmentFooter() {
  return <footer className="home-footer"><div className="container home-footer-grid">
    <div><Brand /><p>Kết nối đúng công việc, mở lối tương lai.<br />Đồng hành cùng hành trình sự nghiệp của bạn.</p></div>
    <div><h2>Dành cho ứng viên</h2><Link href="/tim-viec-lam">Tìm việc làm</Link><Link href="/#ky-nang">Khám phá kỹ năng</Link><Link href="/dang-nhap">Tài khoản của tôi</Link></div>
    <div><h2>Doanh nghiệp</h2><Link href="/#doanh-nghiep">Doanh nghiệp đang tuyển</Link><Link href="/dang-ky">Tạo tài khoản</Link><Link href="/dang-nhap">Đăng nhập</Link></div>
  </div><div className="container home-footer-bottom">© {new Date().getFullYear()} JobConnect. Kết nối cơ hội nghề nghiệp.</div></footer>;
}
