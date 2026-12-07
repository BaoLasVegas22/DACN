import Link from 'next/link';
import { formatSalary } from '../jobs-api';
import { Icon } from './Icon';

export function CompanyLogo({ company }) {
  return <span className={`home-company-logo tone-${company.id % 4}`} aria-hidden="true">{company.logoText}</span>;
}

export function JobCard({ job, saved, disabled, onSave, onOpen }) {
  return <article className="home-job-card">
    <div className="home-job-top"><CompanyLogo company={job.company} /><p className="home-company-name">{job.company.name}</p>
      <button className={`home-icon-button${saved ? ' is-saved' : ''}`} type="button"
        aria-label={`${saved ? 'Bỏ lưu' : 'Lưu'} việc làm ${job.title}`} aria-pressed={saved} disabled={disabled}
        onClick={() => onSave(job.id)}><Icon name="bookmark" size={19} /></button>
    </div>
    <h3><Link className="home-job-title" href={`/viec-lam/${job.id}`}>{job.title}</Link></h3>
    <div className="home-job-meta"><span><Icon name="pin" size={16} />{job.location}</span><span><Icon name="briefcase" size={16} />{job.employmentType}</span></div>
    <div className="home-job-tags">{job.skills.map((skill, index) => <span key={`${skill}-${index}`}>{skill}</span>)}</div>
    <div className="home-job-bottom"><strong>{formatSalary(job.salaryMin, job.salaryMax)}
      {(job.salaryMin != null || job.salaryMax != null) && <small>/ tháng</small>}</strong>
      <button className="home-text-button" type="button" onClick={() => onOpen(job.id)}>Chi tiết</button>
    </div>
  </article>;
}
