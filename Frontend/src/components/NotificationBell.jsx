'use client';

import Link from 'next/link';
import {useState} from 'react';
import {useInfiniteQuery, useMutation, useQuery, useQueryClient} from '@tanstack/react-query';
import {getNotifications, getNotificationUnreadCount, markRead} from '../recruitment-api';
import {Icon} from './Icon';

export function NotificationBell({userId}) {
  const [open, setOpen] = useState(false);
  const [filter, setFilter] = useState('unread');
  const client = useQueryClient();
  const count = useQuery({
    queryKey: ['notifications', 'unread', userId], queryFn: getNotificationUnreadCount,
    retry: false, refetchInterval: 30000,
  });
  const feed = useInfiniteQuery({
    queryKey: ['notifications', 'feed', userId, filter], initialPageParam: 0,
    queryFn: ({pageParam}) => getNotifications(pageParam, filter === 'read'),
    getNextPageParam: (lastPage, pages) => lastPage.length === 100 ? pages.length : undefined,
    enabled: open, retry: false, refetchInterval: open ? 30000 : false,
  });
  const read = useMutation({
    mutationFn: markRead, retry: false,
    onSuccess: () => client.invalidateQueries({queryKey: ['notifications']}),
  });
  const rows = feed.data?.pages.flat() || [];
  const unread = count.data;
  function close(event) {
    event.currentTarget.closest('details').open = false;
  }
  function destination(notification) {
    if (notification.targetType === 'job' && notification.targetId) return `/viec-lam/${notification.targetId}`;
    return `/tai-khoan?tab=${notification.targetType === 'interview' ? 'interviews' : 'applications'}`;
  }

  return <details className="notification-menu" name="header-account" onToggle={event => {
    const next = event.currentTarget.open;
    setOpen(next);
    if (next) { read.reset(); count.refetch(); }
  }}>
    <summary className="notification-trigger" aria-label={`Thông báo${unread === undefined ? '' : `, ${unread} chưa đọc`}`}>
      <Icon name="bell" size={22}/>
      {unread > 0 && <span className="notification-badge" aria-hidden="true">{unread > 99 ? '99+' : unread}</span>}
    </summary>
    <section className="notification-panel" aria-label="Danh sách thông báo">
      <div className="notification-heading"><h2>Thông báo</h2><button type="button" onClick={close} aria-label="Đóng thông báo"><Icon name="close"/></button></div>
      <div className="notification-tabs" role="group" aria-label="Trạng thái thông báo">
        <button type="button" aria-pressed={filter === 'unread'} onClick={() => { setFilter('unread'); read.reset(); }}>Chưa đọc {unread !== undefined && <span className="notification-tab-count">{unread}</span>}</button>
        <button type="button" aria-pressed={filter === 'read'} onClick={() => { setFilter('read'); read.reset(); }}>Đã đọc</button>
      </div>
      <div className="notification-body">
        {count.isError && <p role="alert" className="notification-state">Chưa thể tải số chưa đọc. <button type="button" onClick={() => count.refetch()}>Thử lại</button></p>}
        {feed.isPending ? <p className="notification-state" role="status">Đang tải thông báo…</p>
          : feed.isError && !rows.length ? <div className="notification-state" role="alert"><p>{feed.error.message}</p><button type="button" onClick={() => feed.refetch()}>Thử lại</button></div>
          : !rows.length ? <div className="notification-empty"><Icon name="bell" size={32}/><h3>{filter === 'unread' ? 'Không có thông báo chưa đọc' : 'Chưa có thông báo đã đọc'}</h3><p>{filter === 'unread' ? 'Phản hồi ứng tuyển, lịch phỏng vấn và việc làm mới sẽ xuất hiện ở đây.' : 'Thông báo bạn đã mở hoặc đánh dấu đã đọc sẽ nằm ở mục này.'}</p></div>
          : <ul className="notification-list">{rows.map(notification => <li key={notification.id} className={notification.isRead ? '' : 'is-unread'}>
            <Link href={destination(notification)} onClick={event => { if (!notification.isRead) read.mutate(notification.id); close(event); }}>
              <span className="notification-message">{!notification.isRead && <span className="notification-dot" aria-hidden="true"/>}{notification.message}</span>
              <time dateTime={notification.createdAt}>{new Date(notification.createdAt).toLocaleString('vi-VN')}</time>
            </Link>
            {!notification.isRead && <button type="button" className="notification-read" disabled={read.isPending} onClick={() => read.mutate(notification.id)}>Đánh dấu đã đọc</button>}
          </li>)}</ul>}
        {read.isError && <p className="notification-state" role="alert">{read.error.message}</p>}
        {feed.isError && rows.length > 0 && <p className="notification-state" role="alert">Chưa thể cập nhật thông báo. <button type="button" onClick={() => feed.refetch()}>Thử lại</button></p>}
        {feed.hasNextPage && <button type="button" className="notification-more" disabled={feed.isFetchingNextPage} onClick={() => feed.fetchNextPage()}>{feed.isFetchingNextPage ? 'Đang tải…' : 'Xem thông báo cũ hơn'}</button>}
      </div>
    </section>
  </details>;
}
