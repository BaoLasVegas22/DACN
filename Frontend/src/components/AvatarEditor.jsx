'use client';

import {useEffect, useRef, useState} from 'react';
import {uploadAvatar, deleteAvatar} from '../recruitment-api';
import {useAction, Feedback} from './Portal';
import {Icon} from './Icon';

export function AvatarEditor({avatarUrl = ''}) {
  const input = useRef(null);
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState('');
  const action = useAction([['profile']]);

  useEffect(() => {
    if (!file) { setPreview(''); return; }
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  function choose(event) {
    const selected = event.target.files[0];
    action.reset();
    if (selected && (!['image/jpeg', 'image/png'].includes(selected.type) || selected.size === 0 || selected.size > 2 * 1024 * 1024)) {
      setFile(null);
      input.current.value = '';
      action.mutate(() => Promise.reject(new Error('Chọn ảnh JPG hoặc PNG không quá 2 MB.')));
      return;
    }
    setFile(selected || null);
  }

  function save(remove = false) {
    action.mutate(async () => {
      if (remove) await deleteAvatar();
      else await uploadAvatar(file);
      setFile(null);
      if (input.current) input.current.value = '';
    });
  }

  return <section className="profile-avatar-editor" aria-labelledby="avatar-title">
    <h3 id="avatar-title">Ảnh đại diện</h3>
    <div className="profile-avatar-row">
      <div className="profile-avatar-preview">
        {preview || avatarUrl ? <img src={preview || avatarUrl} alt="Ảnh đại diện của bạn" width="88" height="88"/> : <Icon name="user" size={36}/>}
      </div>
      <div className="profile-avatar-controls">
        <div className="avatar-file-row"><button className="button home-outline" type="button" disabled={action.isPending} onClick={() => input.current?.click()}>Chọn ảnh</button><span className="avatar-file-name">{file?.name || 'Chưa chọn ảnh mới'}</span></div>
        <input ref={input} className="avatar-file-input" id="profile-avatar-file" aria-label="Chọn ảnh đại diện" name="avatar" type="file" accept="image/jpeg,image/png" disabled={action.isPending} onChange={choose} tabIndex={-1}/>
        <p className="portal-footnote">JPG hoặc PNG, tối đa 2 MB. Ảnh được cắt vuông ở giữa.</p>
        <div className="portal-actions">
          <button className="button home-outline" type="button" disabled={!file || action.isPending} onClick={() => save()}>{action.isPending ? 'Đang cập nhật…' : 'Lưu ảnh đại diện'}</button>
          {avatarUrl && <button className="home-text-button portal-danger" type="button" disabled={action.isPending} onClick={() => save(true)}>Xóa ảnh</button>}
        </div>
      </div>
    </div>
    <Feedback action={action}/>
  </section>;
}
