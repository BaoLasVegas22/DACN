'use client';

import { useState } from 'react';
import Link from 'next/link';
import { RegisterForm } from './components/RegisterForm';
import { LoginForm } from './components/LoginForm';
import { Icon } from './components/Icon';
import { registerAccount } from './auth-api';
const careerPortrait = '/images/minh-hoa-su-nghiep.svg';
function Brand() {
    return <a className="brand" href="#co-hoi" aria-label="JobConnect"><span className="brand-symbol"><Icon name="briefcase" size={23}/></span><span>Job<span className="brand-accent">Connect</span></span></a>;
}
function CareerIllustration() {
    return (<div className="career-illustration" aria-hidden="true">
      <div className="illustration-orbit orbit-outer"/>
      <div className="illustration-orbit orbit-inner"/>
      <span className="illustration-star">✳</span>
      <div className="portrait-frame">
        <img src={careerPortrait} alt="" width="340" height="360"/>
        <div className="portrait-caption"><span><Icon name="check" size={14}/></span>Tự tin với bước tiến mới</div>
      </div>
      <div className="match-card"><span className="match-icon"><Icon name="sparkle" size={24}/></span><div><span>Công việc dành cho bạn</span><b>98% phù hợp hồ sơ</b></div><span className="match-score">98<small>%</small></span></div>
      <div className="opportunity-card"><span className="opportunity-check"><Icon name="check" size={20}/></span><div><b>Một khởi đầu mới!</b><span>Sẵn sàng cho cơ hội tiếp theo</span></div></div>
    </div>);
}
export default function App({ mode = 'register' }) {
    const isLogin = mode === 'login';
    const formId = isLogin ? 'dang-nhap' : 'dang-ky';
    const [accountType, setAccountType] = useState('candidate');
    const selectedAccountType = !isLogin && accountType === 'admin' ? 'candidate' : accountType;
    function chooseEmployer() {
        setAccountType('employer');
        document.getElementById(formId)?.scrollIntoView({ block: 'start' });
    }
    return (<>
      <a className="skip-link" href={`#${formId}`}>Đến biểu mẫu {isLogin ? 'đăng nhập' : 'đăng ký'}</a>
      <header className="site-header">
        <div className="container header-inner">
          <Brand />
          <nav className="primary-nav" aria-label="Điều hướng chính">
            <a href="#co-hoi">Cơ hội nghề nghiệp</a>
            <Link href="/dang-nhap" className={isLogin ? 'active' : undefined} aria-current={isLogin ? 'page' : undefined}>Đăng nhập</Link>
            <Link href="/dang-ky" className={!isLogin ? 'active' : undefined} aria-current={!isLogin ? 'page' : undefined}>Tạo tài khoản</Link>
          </nav>
          <button className="employer-link" type="button" onClick={chooseEmployer}><span>Bạn đang tìm nhân tài?</span>Nhà tuyển dụng</button>
        </div>
      </header>

      <main className="container main-content">
        <div className={`registration-layout${isLogin ? ' login-layout' : ''}`}>
          <section className="career-story" id="co-hoi" aria-labelledby="career-title">
            <span className="eyebrow">CƠ HỘI MỚI, PHIÊN BẢN MỚI</span>
            <h2 id="career-title">Hành trình tiếp theo <br />bắt đầu từ bạn.</h2>
            <p>Kết nối với công việc phù hợp và xây dựng tương lai mà bạn mong muốn.</p>
            <CareerIllustration />
            <div className="career-promise"><Icon name="shield" size={21}/><span>Hồ sơ của bạn. Cơ hội của bạn.</span></div>
          </section>
          {isLogin
            ? <LoginForm accountType={selectedAccountType} onAccountTypeChange={setAccountType} />
            : <RegisterForm accountType={selectedAccountType} onAccountTypeChange={setAccountType} onRegister={registerAccount} loginHref="/dang-nhap" />}
        </div>
        <p className="page-caption">Một tài khoản, nhiều cơ hội. Cùng JobConnect tìm bước tiến tiếp theo của bạn.</p>
      </main>

      <footer className="site-footer">
        <div className="container footer-inner"><div><Brand /><p>Kết nối đúng công việc, mở lối tương lai.</p></div><div className="footer-note"><span>Đồng hành cùng hành trình sự nghiệp của bạn.</span><small>© {new Date().getFullYear()} JobConnect.</small></div></div>
      </footer>
    </>);
}
