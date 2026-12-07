'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useMutation } from '@tanstack/react-query';
import { AuthApiError } from '../auth-api';
import { rewriteCvForJob } from '../ai-api';
import { getJob } from '../jobs-api';
import { Icon } from './Icon';

export function CvAssistant({ account, jobs = [] }) {
  const [open, setOpen] = useState(false);
  const [cvText, setCvText] = useState('');
  const [jobDescription, setJobDescription] = useState('');
  const [selectedJob, setSelectedJob] = useState('');
  const [suggestion, setSuggestion] = useState('');
  const [message, setMessage] = useState('');
  const mutation = useMutation({ mutationFn: ({ cv, job }) => rewriteCvForJob(cv, job), onSuccess: value => { setSuggestion(value); setMessage(''); } });

  useEffect(() => {
    if (!open) return undefined;
    function closeOnEscape(event) { if (event.key === 'Escape') setOpen(false); }
    window.addEventListener('keydown', closeOnEscape);
    return () => window.removeEventListener('keydown', closeOnEscape);
  }, [open]);

  async function chooseJob(event) {
    const id = event.target.value;
    setSelectedJob(id);
    setSuggestion('');
    setMessage('');
    if (!id) return;
    try {
      const detail = await getJob(Number(id));
      setJobDescription(`${detail.job.title} — ${detail.job.company.name}\n\nMô tả công việc:\n${detail.description}\n\nYêu cầu:\n${detail.requirements}`.trim());
    } catch {
      setMessage('Chưa tải được mô tả công việc. Bạn có thể dán yêu cầu vào ô bên dưới.');
    }
  }

  function submit(event) {
    event.preventDefault();
    setMessage('');
    setSuggestion('');
    mutation.mutate({ cv: cvText, job: jobDescription });
  }

  async function copySuggestion() {
    try {
      await navigator.clipboard.writeText(suggestion);
      setMessage('Đã sao chép bản đề xuất. Hãy kiểm tra lại trước khi dùng.');
    } catch {
      setMessage('Không thể sao chép tự động. Bạn có thể chọn và sao chép nội dung trong ô kết quả.');
    }
  }

  const isCandidate = account?.accountType === 'candidate';

  return <div className="cv-assistant-root">
    <button className="cv-assistant-launcher" type="button" aria-expanded={open} aria-controls="cv-assistant-panel" onClick={() => setOpen(value => !value)}>
      <Icon name="sparkle" size={21} /><span>JobBot · AI chỉnh CV</span>
    </button>
    {open && <section className="cv-assistant-panel" id="cv-assistant-panel" role="dialog" aria-modal="false" aria-labelledby="cv-assistant-title">
      <div className="cv-assistant-heading"><div className="cv-assistant-avatar"><Icon name="sparkle" size={22} /></div><div><h2 id="cv-assistant-title">JobBot hỗ trợ CV</h2><p>Điều chỉnh nội dung CV theo công việc bạn chọn</p></div><button className="cv-assistant-close" type="button" aria-label="Đóng trợ lý AI" onClick={() => setOpen(false)}>×</button></div>
      {!isCandidate ? <div className="cv-assistant-login"><p>Đăng nhập bằng tài khoản ứng viên để dùng trợ lý CV.</p><Link className="button primary" href="/dang-nhap">Đăng nhập</Link></div> : <form className="cv-assistant-form" onSubmit={submit}>
        {jobs.length > 0 && <label>Chọn tin tuyển dụng<select value={selectedJob} onChange={chooseJob}><option value="">Hoặc tự dán yêu cầu bên dưới</option>{jobs.map(job => <option key={job.id} value={job.id}>{job.title} · {job.company.name}</option>)}</select></label>}
        <label>Nội dung CV<textarea required minLength={30} maxLength={12000} rows={5} value={cvText} onChange={event => setCvText(event.target.value)} placeholder="Dán nội dung CV của bạn vào đây…" /></label>
        <label>Yêu cầu công việc<textarea required minLength={20} maxLength={12000} rows={4} value={jobDescription} onChange={event => { setJobDescription(event.target.value); setSelectedJob(''); }} placeholder="Chọn một tin phía trên hoặc dán mô tả và yêu cầu công việc…" /></label>
        <p className="cv-assistant-privacy">Khi bấm tạo đề xuất, nội dung bạn nhập sẽ được gửi tới OpenAI để xử lý. AI chỉ đề xuất câu chữ, không tự lưu CV. Vui lòng kiểm tra thông tin trước khi sử dụng.</p>
        {mutation.isError && <p className="cv-assistant-error" role="alert">{mutation.error instanceof AuthApiError ? mutation.error.message : 'Chưa thể tạo đề xuất. Vui lòng thử lại.'}</p>}
        {message && <p className="cv-assistant-message" role="status">{message}</p>}
        <button className="button primary cv-assistant-submit" type="submit" disabled={mutation.isPending}>{mutation.isPending ? 'JobBot đang xem CV…' : 'Tạo đề xuất chỉnh CV'}</button>
        {suggestion && <div className="cv-assistant-result"><div><h3>Bản đề xuất của JobBot</h3><button className="button home-outline" type="button" onClick={copySuggestion}>Sao chép</button></div><textarea aria-label="Bản CV đề xuất, có thể chỉnh sửa" rows={12} value={suggestion} onChange={event => setSuggestion(event.target.value)} /><p>Đây là bản nháp. Chỉnh lại mọi chi tiết để bảo đảm đúng với kinh nghiệm thật của bạn.</p></div>}
      </form>}
    </section>}
  </div>;
}
