import React, { useEffect, useState } from 'react';
import { uploadProfileImage, updateProfileBio } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { getImageUrl } from '../../utils/imageUtils';
import ProfilePhotoCropper from './ProfilePhotoCropper';

export default function ProfileImages() {
  const { user, updateUserState } = useAuth();
  const [file, setFile] = useState(null);
  const [bio, setBio] = useState(user?.bio || '');
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  useEffect(() => { setBio(user?.bio || ''); }, [user?.bio]);

  const selectFile = event => {
    const selected = event.target.files?.[0]; event.target.value = '';
    if (!selected) return;
    if (!['image/jpeg', 'image/png'].includes(selected.type) || selected.size > 5 * 1024 * 1024) { setMessage('Choisissez une image JPEG ou PNG de 5 Mo maximum.'); return; }
    setMessage(''); setFile(selected);
  };
  const savePhoto = async cropped => {
    setFile(null); setBusy(true); setMessage('');
    try { const updated = await uploadProfileImage('profile', cropped); updateUserState({ ...user, profileImageUrl: updated.profileImageUrl }); setMessage('Photo enregistrée.'); }
    catch (error) { setMessage(error.response?.data?.message || 'Impossible d’enregistrer cette photo.'); }
    finally { setBusy(false); }
  };
  const saveBio = async event => {
    event.preventDefault(); setBusy(true); setMessage('');
    try { await updateProfileBio(bio); updateUserState({ ...user, bio: bio.trim() }); setMessage('Description enregistrée.'); }
    catch (error) { setMessage(error.response?.data?.message || 'Impossible d’enregistrer la description.'); }
    finally { setBusy(false); }
  };
  return <section className="profile-card profile-images-settings"><h2>Votre profil public</h2><p>Ajoutez une photo et une description pour vous présenter.</p>
    <div className="profile-photo-settings"><div className="public-profile-avatar">{user?.profileImageUrl ? <img src={getImageUrl(user.profileImageUrl)} alt="Votre photo de profil" /> : (user?.firstName || '?').charAt(0).toUpperCase()}</div><label className="profile-photo-upload">Choisir une photo<input type="file" accept="image/jpeg,image/png" disabled={busy} onChange={selectFile}/></label><span>JPEG ou PNG, 5 Mo maximum</span></div>
    <form className="profile-bio-form" onSubmit={saveBio}><label htmlFor="profile-bio">Description du compte</label><textarea id="profile-bio" value={bio} maxLength={1000} rows={4} onChange={event => setBio(event.target.value)} placeholder="Présentez-vous en quelques mots…"/><small>{bio.length} / 1 000 caractères</small><button type="submit" className="agency-btn-submit" disabled={busy}>Enregistrer la description</button></form>
    {message && <p role="status">{message}</p>}{file && <ProfilePhotoCropper file={file} onCancel={() => setFile(null)} onConfirm={savePhoto}/>}
  </section>;
}
