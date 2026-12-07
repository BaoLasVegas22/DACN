'use client';

import {useState} from 'react';
import Link from 'next/link';
import {usePathname} from 'next/navigation';
import {AiChat, AiReadiness, useAiStatus} from './AiShared';
import {Icon} from './Icon';
import {QueryState, useSession} from './Portal';

function BotContent({account, open, close, pathname}) {
  const candidate = account?.accountType === 'candidate';
  const useInlineChat = candidate && pathname === '/goi-y-viec-lam';
  const status = useAiStatus(open && candidate && !useInlineChat);
  const [consent, setConsent] = useState(false);

  if (!account) return <><p>Đăng nhập để hỏi JobBot về việc làm và hồ sơ của bạn.</p><Link className="button primary" href="/dang-nhap" onClick={close}>Đăng nhập</Link></>;
  if (useInlineChat) return <><p>Hỏi trợ lý về CV bạn đang chọn trên trang này.</p><a href="#hoi-tro-ly" className="button primary" onClick={close}>Đến cuộc trò chuyện</a></>;
  if (!candidate) return <><p>Chọn vị trí tuyển dụng và những hồ sơ đã đồng ý cho phân tích. Bạn có thể hỏi về kinh nghiệm của ứng viên hoặc chuẩn bị câu hỏi phỏng vấn.</p><Link className="button primary" href="/nha-tuyen-dung?tab=screening" onClick={close}>Mở trợ lý so khớp CV</Link></>;

  return <>
    <AiReadiness query={status}/>
    {status.data?.available && <label className="portal-check">
      <input type="checkbox" checked={consent} onChange={e=>setConsent(e.target.checked)}/>
      <span>Tôi đồng ý gửi câu hỏi và nội dung chuyên môn trong CV mặc định (hoặc hồ sơ cá nhân) đến DeepSeek.</span>
    </label>}
    {status.data && <div hidden={!status.data.available}><AiChat compact status={status} consent={consent}/></div>}
  </>;
}

function BotPanel({open, close, pathname}) {
  const session = useSession();
  if (session.isPending || session.isError) return <QueryState query={session}/>;
  return <BotContent key={session.data?.id || 'guest'} account={session.data} open={open} close={close} pathname={pathname}/>;
}

function Launcher({pathname}) {
  const [opened, setOpened] = useState(false);
  const [open, setOpen] = useState(false);
  function close() { document.getElementById('jobbot-panel')?.hidePopover(); }

  return <aside className="jobbot" aria-label="Trợ lý tuyển dụng">
    <button type="button" className="jobbot-button" popoverTarget="jobbot-panel" aria-haspopup="dialog" aria-label="Mở trợ lý AI JobBot" title="Hỏi JobBot">
      <img src="/jobbot.svg" width="56" height="56" alt=""/>
    </button>
    <div id="jobbot-panel" className="jobbot-panel" popover="auto" role="dialog" aria-labelledby="jobbot-title"
      onToggle={event=>{const visible = event.newState === 'open'; setOpen(visible); if (visible) setOpened(true);}}>
      <header><div><h2 id="jobbot-title">JobBot</h2><p>Trợ lý tuyển dụng AI</p></div>
        <button type="button" popoverTarget="jobbot-panel" popoverTargetAction="hide" aria-label="Đóng JobBot" autoFocus><Icon name="close"/></button>
      </header>
      <div className="jobbot-body">{opened && <BotPanel open={open} close={close} pathname={pathname}/>}</div>
    </div>
  </aside>;
}

export default function JobBot() {
  const pathname = usePathname();
  return <Launcher key={pathname} pathname={pathname}/>;
}
