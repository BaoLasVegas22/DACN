'use client';

import { useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AuthApiError, getCurrentAccount } from './auth-api';
import { getSavedJobIds, setJobSaved } from './jobs-api';

export function useJobBookmarks() {
  const router = useRouter();
  const client = useQueryClient();
  const session = useQuery({ queryKey: ['auth', 'me'], queryFn: getCurrentAccount, retry: false, gcTime: 0, networkMode: 'always' });
  const savedKey = ['jobs', 'saved', session.data?.id];
  const bookmarks = useQuery({ queryKey: savedKey, queryFn: getSavedJobIds, enabled: session.data?.accountType === 'candidate',
    retry: false, gcTime: 0, networkMode: 'always' });
  const [notice, setNotice] = useState(null);
  const saving = useRef(false);
  const mutation = useMutation({ mutationKey: ['jobs', 'save'], mutationFn: ({ id, value }) => setJobSaved(id, value),
    retry: false, gcTime: 0, networkMode: 'always' });

  async function toggleSaved(id) {
    if (saving.current) return;
    if (!session.data) { router.push('/dang-nhap'); return; }
    if (session.data.accountType !== 'candidate') { setNotice('Chức năng lưu việc làm dành cho tài khoản ứng viên.'); return; }
    if (!bookmarks.isSuccess) { setNotice('Chưa thể đọc danh sách đã lưu. Vui lòng thử tải lại danh sách.'); return; }
    saving.current = true;
    const value = !bookmarks.data.includes(id);
    try {
      const response = await mutation.mutateAsync({ id, value });
      client.setQueryData(savedKey, current => value ? [...new Set([...(current || []), id])] : (current || []).filter(item => item !== id));
      client.invalidateQueries({queryKey:['jobs','saved','details']});
      setNotice(response.message);
    } catch (error) {
      setNotice(error instanceof AuthApiError ? error.message : 'Chưa thể cập nhật việc làm đã lưu. Vui lòng thử lại.');
      if (error.code === 'AUTHENTICATION_REQUIRED') client.invalidateQueries({ queryKey: ['auth', 'me'] });
    } finally {
      saving.current = false;
      mutation.reset();
    }
  }

  return { session, bookmarks, notice, setNotice, toggleSaved, saving: mutation.isPending };
}
