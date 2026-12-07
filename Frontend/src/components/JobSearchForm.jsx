'use client';

import { useState } from 'react';
import { Icon } from './Icon';

export function JobSearchForm({ filters, locations = [], onSearch }) {
  const [keyword, setKeyword] = useState(filters.q);
  const [location, setLocation] = useState(filters.location);
  return <form className="home-search" role="search" onSubmit={event => { event.preventDefault(); onSearch({ q: keyword, location }); }}>
    <div className="home-keyword"><Icon name="search" size={21} />
      <div><label htmlFor="job-keyword">Từ khóa tìm kiếm</label>
        <input id="job-keyword" name="q" value={keyword} onChange={event => setKeyword(event.target.value)}
          placeholder="Vị trí, kỹ năng hoặc tên công ty" maxLength={200} /></div>
    </div>
    <div className="home-location"><Icon name="pin" size={19} />
      <div><label htmlFor="job-location">Địa điểm làm việc</label>
      <select id="job-location" name="location" value={location} onChange={event => setLocation(event.target.value)}>
        <option value="">Tất cả địa điểm</option>
        {[...new Set([...locations, ...(location ? [location] : [])])].map(city => <option key={city}>{city}</option>)}
      </select></div>
    </div>
    <button className="button primary" type="submit"><Icon name="search" size={19} />Tìm việc ngay</button>
  </form>;
}
