'use client';

import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getCurrentAccount } from '../auth-api';
import { addCandidateCv, deleteCandidateCv, getCandidateCvs, getCandidateProfile, saveCandidateProfile, setDefaultCandidateCv, uploadCandidateCv } from '../candidate-api';
import { RecruitmentFooter, RecruitmentHeader } from './RecruitmentLayout';

const empty = { desiredTitle: '', phone: '', location: '', skills: '', bio: '' };
export function CandidateProfile() {
  const client = useQueryClient();
  const session = useQuery({ queryKey: ['auth', 'me'], queryFn: getCurrentAccount, retry: false, gcTime: 0 });
  const profile = useQuery({ queryKey: ['candidate', 'profile'], queryFn: getCandidateProfile, enabled: session.data?.accountType === 'candidate', retry: false });
  const cvs = useQuery({ queryKey: ['candidate', 'cvs'], queryFn: getCandidateCvs, enabled: session.data?.accountType === 'candidate', retry: false });
  const [form, setForm] = useState(null);
  const [cvForm, setCvForm] = useState({ fileName: '', fileUrl: '' });
  const [cvFile, setCvFile] = useState(null);
  const save = useMutation({ mutationFn: saveCandidateProfile, onSuccess: data => { client.setQueryData(['candidate', 'profile'], data); setForm(data); } });
  const add = useMutation({ mutationFn: addCandidateCv, onSuccess: () => { setCvForm({ fileName: '', fileUrl: '' }); client.invalidateQueries({ queryKey: ['candidate', 'cvs'] }); } });
  const upload = useMutation({ mutationFn: uploadCandidateCv, onSuccess: () => { setCvFile(null); client.invalidateQueries({ queryKey: ['candidate', 'cvs'] }); } });
  const remove = useMutation({ mutationFn: deleteCandidateCv, onSuccess: () => client.invalidateQueries({ queryKey: ['candidate', 'cvs'] }) });
  const makeDefault = useMutation({ mutationFn: setDefaultCandidateCv, onSuccess: () => client.invalidateQueries({ queryKey: ['candidate', 'cvs'] }) });
  const values = form || profile.data || empty;
  if (session.isPending) return <main className="container profile-page"><p>Đang tải hồ sơ…</p></main>;
  return <><RecruitmentHeader session={session} active="profile" /><main className="container profile-page">
    <div className="page-heading"><div><span className="eyebrow">HỒ SƠ ỨNG VIÊN</span><h1>Hồ sơ nghề nghiệp</h1><p>Cập nhật thông tin để nhà tuyển dụng hiểu bạn rõ hơn.</p></div></div>
    {!session.data && <section className="empty-panel"><h2>Đăng nhập để quản lý hồ sơ</h2><p>Thông tin hồ sơ và CV của bạn sẽ được lưu an toàn.</p></section>}
    {session.data?.accountType !== 'candidate' && session.data && <section className="empty-panel"><h2>Tính năng dành cho ứng viên</h2></section>}
    {session.data?.accountType === 'candidate' && <>
      <section className="form-panel"><div className="section-heading"><h2>Thông tin cá nhân</h2><p>{values.email}</p></div><form onSubmit={event => { event.preventDefault(); save.mutate(form || values); }}><div className="form-grid">
        <label>Họ và tên<input value={values.fullName || ''} disabled /></label><label>Vị trí mong muốn<input value={values.desiredTitle || ''} onChange={e => setForm({ ...values, desiredTitle: e.target.value })} placeholder="Ví dụ: Frontend Developer" /></label>
        <label>Số điện thoại<input value={values.phone || ''} onChange={e => setForm({ ...values, phone: e.target.value })} /></label><label>Khu vực<input value={values.location || ''} onChange={e => setForm({ ...values, location: e.target.value })} placeholder="Hà Nội, TP.HCM…" /></label>
        <label className="wide">Kỹ năng<input value={values.skills || ''} onChange={e => setForm({ ...values, skills: e.target.value })} placeholder="Java, React, SQL…" /></label>
        <label className="wide">Giới thiệu<textarea rows="5" value={values.bio || ''} onChange={e => setForm({ ...values, bio: e.target.value })} placeholder="Tóm tắt kinh nghiệm và mục tiêu nghề nghiệp" /></label>
      </div><button className="button primary" disabled={save.isPending}>{save.isPending ? 'Đang lưu…' : 'Lưu hồ sơ'}</button>{save.isSuccess && <span className="inline-success">Đã lưu</span>}{save.isError && <p className="feedback feedback-error">Chưa thể lưu hồ sơ.</p>}</form></section>
      <section className="form-panel"><div className="section-heading"><h2>CV của tôi</h2><p>Tải file CV tối đa 5MB hoặc thêm đường dẫn có sẵn.</p></div><form onSubmit={event => { event.preventDefault(); if (cvFile) upload.mutate(cvFile); else if (cvForm.fileName.trim()) add.mutate(cvForm); }}><div className="form-grid"><label>File CV<input type="file" accept=".pdf,.doc,.docx" onChange={e => setCvFile(e.target.files?.[0] || null)} /></label><label>Tên CV / đường dẫn<input value={cvForm.fileName} onChange={e => setCvForm({ ...cvForm, fileName: e.target.value })} placeholder="CV Frontend 2026.pdf" /></label><label className="wide">Đường dẫn CV<input value={cvForm.fileUrl} onChange={e => setCvForm({ ...cvForm, fileUrl: e.target.value })} placeholder="https://…" /></label></div><button className="button primary" disabled={add.isPending || upload.isPending}>{add.isPending || upload.isPending ? 'Đang lưu…' : 'Thêm CV'}</button></form><div className="cv-list">{cvs.data?.map(item => <article className="cv-item" key={item.id}><div><strong>{item.fileUrl ? <a href={item.fileUrl}>{item.fileName}</a> : item.fileName}</strong>{item.defaultCv && <span className="status-tag success">Mặc định</span>}<small>{new Date(item.createdAt).toLocaleDateString('vi-VN')}</small></div><div className="application-actions">{!item.defaultCv && <button className="button quiet" type="button" onClick={() => makeDefault.mutate(item.id)}>Chọn mặc định</button>}<button className="button quiet" type="button" onClick={() => remove.mutate(item.id)}>Xóa</button></div></article>)}</div></section>
    </>}
  </main><RecruitmentFooter /></>;
}
