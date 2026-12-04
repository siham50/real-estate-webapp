import React, { useState } from 'react';
import { uploadProfileImage } from '../../services/api';

export default function ProfileImages() {
  const [busy, setBusy] = useState('');
  const [message, setMessage] = useState('');
  const upload = async (kind, event) => {
    const file = event.target.files?.[0]; event.target.value = '';
    if (!file) return;
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) { setMessage('Choisissez une image JPEG ou PNG de 5 Mo maximum.'); return; }
    setBusy(kind); setMessage('');
    try { await uploadProfileImage(kind, file); setMessage('Image enregistrée. Elle apparaît sur votre profil public.'); }
    catch (error) { setMessage(error.response?.data?.message || 'Impossible d’enregistrer cette image.'); }
    finally { setBusy(''); }
  };
  return <section className="profile-card profile-images-settings"><h2>Photo et bannière du profil public</h2><p>Images facultatives, JPEG ou PNG, 5 Mo maximum par image.</p><div className="profile-image-controls"><label>Photo de profil<input type="file" accept="image/jpeg,image/png" disabled={Boolean(busy)} onChange={e => upload('profile', e)}/></label><label>Bannière<input type="file" accept="image/jpeg,image/png" disabled={Boolean(busy)} onChange={e => upload('banner', e)}/></label></div>{message && <p role="status">{message}</p>}</section>;
}
