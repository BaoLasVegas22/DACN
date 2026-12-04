'use client';
import Link from 'next/link';
import { useQuery } from '@tanstack/react-query';
import { getCurrentAccount } from '../auth-api';
import { getRecommendations } from '../ai-api';
import { RecruitmentFooter, RecruitmentHeader } from './RecruitmentLayout';
export function Recommendations() {
  const session = useQuery({ queryKey: ['auth', 'me'], queryFn: getCurrentAccount, retry: false, gcTime: 0 });
  const recommendations = useQuery({ queryKey: ['ai', 'recommendations'], queryFn: getRecommendations, enabled: session.data?.accountType === 'candidate', retry: false });
  return <><RecruitmentHeader session={session} active="recommendations" /><main className="container recommendations-page"><div className="page-heading"><span className="eyebrow">GỢI Ý THÔNG MINH</span><h1>Việc làm phù hợp với bạn</h1><p>Dựa trên kỹ năng trong hồ sơ ứng viên.</p></div>{!session.data && <section className="empty-panel"><h2>Đăng nhập để xem gợi ý</h2><Link className="button primary" href="/dang-nhap">Đăng nhập</Link></section>}{session.data?.accountType === 'candidate' && <div className="recommendation-grid">{recommendations.data?.map(item => <article className="recommendation-card" key={item.jobId}><span className="status-tag success">Phù hợp {item.matchScore}%</span><h2>{item.title}</h2><p>{item.companyName} · {item.location}</p><div className="home-job-tags">{item.matchedSkills.map(skill => <span key={skill}>{skill}</span>)}</div><Link className="button quiet" href={`/tim-viec-lam?job=${item.jobId}`}>Xem việc làm</Link></article>)}</div>}</main><RecruitmentFooter /></>;
}
