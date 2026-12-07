import { Icon } from './Icon';

export function CareerIllustration({ home = false }) {
  return <div className="career-illustration" aria-hidden="true">
    <div className="illustration-orbit orbit-outer" />
    <div className="illustration-orbit orbit-inner" />
    <span className="illustration-star">✳</span>
    <div className="portrait-frame">
      <img src="/images/minh-hoa-su-nghiep.svg" alt="" width="340" height="360" />
      <div className="portrait-caption"><span><Icon name="check" size={14} /></span>Tự tin với bước tiến mới</div>
    </div>
    <div className="match-card"><span className="match-icon"><Icon name="sparkle" size={24} /></span>
      <div><span>Công việc dành cho bạn</span><b>{home ? 'Khám phá cơ hội phù hợp' : 'Khám phá cơ hội mới'}</b></div>
      {!home && <span className="match-score"><Icon name="check" size={20}/></span>}
    </div>
    <div className="opportunity-card"><span className="opportunity-check"><Icon name="check" size={20} /></span>
      <div><b>Một khởi đầu mới!</b><span>Sẵn sàng cho cơ hội tiếp theo</span></div>
    </div>
  </div>;
}
