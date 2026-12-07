'use client';
export default function Error({reset}){return <main className="container system-state"><section className="system-state-card"><span className="eyebrow">KẾT NỐI TẠM GIÁN ĐOẠN</span><h1>Chưa thể tải nội dung</h1><p>Dịch vụ đang gián đoạn. Vui lòng thử lại sau một chút để tiếp tục.</p><button className="button primary" onClick={reset}>Thử lại</button></section></main>;}
