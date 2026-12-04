'use client';

import Link from 'next/link';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getCurrentAccount } from '../auth-api';
import { getMyApplications, withdrawApplication } from '../applications-api';
import { getMyInterviews, updateInterviewStatus } from '../interviews-api';
import { RecruitmentFooter, RecruitmentHeader } from './RecruitmentLayout';

const labels = { SUBMITTED: 'Đã gửi', REVIEWING: 'Đang xem xét', INTERVIEW: 'Mời phỏng vấn', ACCEPTED: 'Đã nhận', REJECTED: 'Đã từ chối', WITHDRAWN: 'Đã rút' };
const tagClass = { SUBMITTED: '', REVIEWING: 'warning', INTERVIEW: 'success', ACCEPTED: 'success', REJECTED: 'error', WITHDRAWN: '' };

export function Applications() {
  const client = useQueryClient();
  const session = useQuery({ queryKey: ['auth', 'me'], queryFn: getCurrentAccount, retry: false, gcTime: 0 });
  const applications = useQuery({ queryKey: ['applications', 'mine'], queryFn: getMyApplications, enabled: session.data?.accountType === 'candidate', retry: false });
  const interviews = useQuery({ queryKey: ['interviews', 'mine'], queryFn: getMyInterviews, enabled: session.data?.accountType === 'candidate', retry: false });
  const withdrawal = useMutation({ mutationFn: withdrawApplication, onSuccess: () => client.invalidateQueries({ queryKey: ['applications', 'mine'] }) });
  const interviewStatus = useMutation({ mutationFn: ({ id, status }) => updateInterviewStatus(id, status), onSuccess: () => client.invalidateQueries({ queryKey: ['interviews', 'mine'] }) });

  return <><RecruitmentHeader session={session} active="applications" /><main className="container applications-page">
    <div className="page-heading"><div><span className="eyebrow">GÓC ỨNG VIÊN</span><h1>Hành trình ứng tuyển</h1><p>Mỗi lần ứng tuyển là một bước gần hơn đến công việc phù hợp.</p></div><Link className="button primary" href="/tim-viec-lam">Tìm thêm việc làm</Link></div>
    {!session.isPending && !session.data && <section className="empty-panel"><h2>Đăng nhập để xem đơn ứng tuyển</h2><p>Quản lý tiến trình ứng tuyển và lời mời phỏng vấn tại đây.</p><Link className="button primary" href="/dang-nhap">Đăng nhập</Link></section>}
    {session.data?.accountType !== 'candidate' && session.data && <section className="empty-panel"><h2>Tính năng dành cho ứng viên</h2><p>Hãy đăng nhập bằng tài khoản ứng viên để xem đơn ứng tuyển.</p></section>}
    {session.data?.accountType === 'candidate' && <section className="application-panel"><div className="section-heading"><div><h2>Đơn ứng tuyển của tôi</h2><p>Theo dõi các cơ hội bạn đã gửi hồ sơ.</p></div><span className="muted-count">{applications.data?.length ?? 0} đơn</span></div>
      {applications.isPending && <p role="status">Đang tải đơn ứng tuyển…</p>}
      {applications.isError && <p className="feedback feedback-error" role="alert">Chưa thể tải đơn ứng tuyển. Vui lòng thử lại.</p>}
      {!applications.isPending && !applications.isError && !applications.data?.length && <div className="empty-state"><p>Chưa có đơn ứng tuyển nào.</p><Link href="/tim-viec-lam">Khám phá việc làm</Link></div>}
      <div className="application-list">{applications.data?.map(item => <article className="application-item" key={item.id}><div><h3><Link href={`/tim-viec-lam?job=${item.jobId}`}>{item.jobTitle}</Link></h3><p>{item.companyName}</p><small>{new Date(item.createdAt).toLocaleDateString('vi-VN')}</small></div><div className="application-actions"><span className={`status-tag ${tagClass[item.status]}`}>{labels[item.status]}</span>{!['WITHDRAWN', 'ACCEPTED', 'REJECTED'].includes(item.status) && <button className="button quiet" type="button" disabled={withdrawal.isPending} onClick={() => withdrawal.mutate(item.id)}>Rút đơn</button>}</div></article>)}</div>
    </section>}
    {session.data?.accountType === 'candidate' && <section className="application-panel interview-panel"><div className="section-heading"><div><h2>Lịch phỏng vấn</h2><p>Các lời mời phỏng vấn đang chờ bạn xác nhận.</p></div></div>{!interviews.data?.length ? <div className="empty-state"><p>Chưa có lịch phỏng vấn.</p></div> : <div className="application-list">{interviews.data.map(item => <article className="application-item" key={item.id}><div><h3>{item.jobTitle}</h3><p>{item.companyName} · {item.mode}{item.location ? ` · ${item.location}` : ''}</p><small>{new Date(item.scheduledAt).toLocaleString('vi-VN')}</small></div><div className="application-actions"><span className="status-tag warning">{item.status}</span>{item.status === 'INVITED' && <><button className="button quiet" onClick={() => interviewStatus.mutate({ id: item.id, status: 'CONFIRMED' })}>Xác nhận</button><button className="button quiet" onClick={() => interviewStatus.mutate({ id: item.id, status: 'DECLINED' })}>Từ chối</button></>}</div></article>)}</div>}</section>}
  </main><RecruitmentFooter /></>;
}
