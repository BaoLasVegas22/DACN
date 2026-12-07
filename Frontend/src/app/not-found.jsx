import Link from 'next/link';
import {Brand} from '../components/Brand';

export default function NotFound(){
 return <main className="container system-state"><section className="system-state-card">
  <Brand/>
  <span className="eyebrow">KHÔNG TÌM THẤY NỘI DUNG</span>
  <h1>Trang này không còn khả dụng</h1>
  <p>Liên kết có thể đã thay đổi hoặc tin tuyển dụng đã ngừng hiển thị. Bạn có thể tìm những cơ hội khác đang mở.</p>
  <div className="portal-actions"><Link className="button primary" href="/tim-viec-lam">Tìm việc làm</Link><Link className="button home-outline" href="/">Về JobConnect</Link></div>
 </section></main>;
}
