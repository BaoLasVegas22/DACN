'use client';

import { useState } from 'react';
import { Icon } from './Icon';

export function JobSearchForm({ filters, locations = [], onSearch }) {
  const [keyword, setKeyword] = useState(filters.q);
  const [location, setLocation] = useState(filters.location);
  return <form className="home-search" role="search" onSubmit={event => { event.preventDefault(); onSearch({ q: keyword, location }); }}>
    <div className="home-keyword"><Icon name="search" size={21} />
      <label className="sr-only" htmlFor="job-keyword">Vị trí, kỹ năng hoặc tên công ty</label>
      <input id="job-keyword" name="q" value={keyword} onChange={event => setKeyword(event.target.value)}
        placeholder="Vị trí, kỹ năng hoặc tên công ty" maxLength={200} />
    </div>
    <div className="home-location"><Icon name="pin" size={19} />
      <label className="sr-only" htmlFor="job-location">Địa điểm làm việc</label>
      <select id="job-location" name="location" value={location} onChange={event => setLocation(event.target.value)}>
        <option value="">Tất cả địa điểm</option>
        {[...new Set([...locations, ...(location ? [location] : [])])].map(city => <option key={city}>{city}</option>)}
      </select>
    </div>
    <button className="button primary" type="submit">Tìm việc ngay</button>
  </form>;
}
