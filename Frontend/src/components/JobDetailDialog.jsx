'use client';

import { useEffect, useRef, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { getCurrentAccount } from '../auth-api';
import { applyForJob } from '../applications-api';
import { formatSalary, getJob } from '../jobs-api';
import { Icon } from './Icon';

export function JobDetailDialog({ id, onClose, onSave, saved, saving }) {
  const dialog = useRef(null);
  const detail = useQuery({ queryKey: ['jobs', 'detail', id], queryFn: () => getJob(id), retry: false, networkMode: 'always' });
  const session = useQuery({ queryKey: ['auth', 'me'], queryFn: getCurrentAccount, retry: false, gcTime: 0 });
  const client = useQueryClient();
  const [coverLetter, setCoverLetter] = useState('');
  const application = useMutation({ mutationFn: () => applyForJob(id, { coverLetter }), onSuccess: () => client.invalidateQueries({ queryKey: ['applications', 'mine'] }) });
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => { element.close(); };
  }, []);
  const data = detail.data;
  return <dialog ref={dialog} className="home-job-dialog" aria-labelledby="job-detail-title"
    onCancel={onClose} onClick={event => { if (event.target === event.currentTarget) onClose(); }}>
    <div className="home-dialog-heading">
      <h2 id="job-detail-title">{data?.job.title || 'Chi tiết việc làm'}</h2>
      <button className="home-icon-button" type="button" onClick={onClose} aria-label="Đóng chi tiết việc làm"><Icon name="close" /></button>
    </div>
    {detail.isPending && <p role="status">Đang tải chi tiết việc làm…</p>}
    {detail.isError && <div role="alert"><p>{detail.error.message}</p><button className="button demo-button" onClick={() => detail.refetch()}>Thử lại</button></div>}
    {data && <>
      <p className="home-detail-company"><Link href={`/doanh-nghiep/${data.job.company.id}`}>{data.job.company.name}</Link></p>
      <p><Link className="button primary" href={`/viec-lam/${data.job.id}`}>Xem tin và ứng tuyển</Link></p>
      <div className="home-detail-facts">
        <div><small>Mức lương / tháng</small><strong>{formatSalary(data.job.salaryMin, data.job.salaryMax)}</strong></div>
        <div><small>Địa điểm</small><strong>{data.job.location}</strong></div>
        <div><small>Kinh nghiệm</small><strong>{data.job.experienceYears ? `Từ ${data.job.experienceYears} năm` : 'Không yêu cầu'}</strong></div>
      </div>
      <div className="home-job-tags">{data.job.skills.map((skill, index) => <span key={`${skill}-${index}`}>{skill}</span>)}</div>
      <section><h3>Mô tả công việc</h3><p className="home-detail-text">{data.description}</p></section>
      <section><h3>Yêu cầu ứng viên</h3><p className="home-detail-text">{data.requirements}</p></section>
      <section><h3>Quyền lợi</h3><p className="home-detail-text">{data.benefits}</p></section>
      {data.job.expiresAt && <p>Hạn ứng tuyển: {new Intl.DateTimeFormat('vi-VN').format(new Date(data.job.expiresAt))}</p>}
      {session.data?.accountType === 'candidate' ? <section className="job-apply-box"><h3>Ứng tuyển ngay</h3><textarea rows="3" value={coverLetter} onChange={event => setCoverLetter(event.target.value)} placeholder="Lời nhắn ngắn cho nhà tuyển dụng (không bắt buộc)" /><button className="button primary" type="button" disabled={application.isPending} onClick={() => application.mutate()}>{application.isPending ? 'Đang gửi…' : 'Gửi đơn ứng tuyển'}</button>{application.isSuccess && <span className="inline-success">Đã gửi đơn</span>}{application.isError && <p className="feedback feedback-error">{application.error.message}</p>}</section> : !session.data && <p className="job-login-note"><Link href="/dang-nhap">Đăng nhập</Link> để ứng tuyển công việc này.</p>}
      <button className="button primary" type="button" disabled={saving} onClick={() => onSave(data.job.id)}>
        <Icon name="bookmark" />{saving ? 'Đang cập nhật…' : saved ? 'Bỏ lưu việc làm' : 'Lưu việc làm'}
      </button>
    </>}
  </dialog>;
}
