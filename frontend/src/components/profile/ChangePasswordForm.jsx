import React, { useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import { changePassword } from '../../services/api';
import PasswordInput from '../PasswordInput';

export default function ChangePasswordForm() {
  const { user } = useAuth();
  const [currentPassword, setCurrent] = useState('');
  const [newPassword, setNew] = useState('');
  const [confirmPassword, setConfirm] = useState('');
  const [feedback, setFeedback] = useState(null);
  const [saving, setSaving] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    setFeedback(null);
    if (newPassword !== confirmPassword) {
      setFeedback({ error: true, message: 'Les mots de passe ne correspondent pas.' });
      return;
    }
    setSaving(true);
    try {
      await changePassword(user.id, { currentPassword, newPassword, confirmPassword });
      setCurrent(''); setNew(''); setConfirm('');
      setFeedback({ error: false, message: 'Votre mot de passe a été modifié.' });
    } catch (error) {
      setFeedback({ error: true, message: error.message });
    } finally { setSaving(false); }
  };

  return <section style={{ marginTop: 32 }}>
    <h3>Modifier le mot de passe</h3>
    {feedback && <div role="alert" className={`auth-alert ${feedback.error ? 'auth-alert-error' : 'auth-alert-success'}`}>{feedback.message}</div>}
    <form onSubmit={submit} className="profile-form">
      <div className="form-group"><label htmlFor="current-password">Mot de passe actuel</label><PasswordInput id="current-password" autoComplete="current-password" className="input-field" required value={currentPassword} onChange={e => setCurrent(e.target.value)} /></div>
      <div className="form-group"><label htmlFor="new-password">Nouveau mot de passe (8 caractères minimum)</label><PasswordInput id="new-password" autoComplete="new-password" className="input-field" required minLength={8} maxLength={72} value={newPassword} onChange={e => setNew(e.target.value)} /></div>
      <div className="form-group"><label htmlFor="confirm-password">Confirmer le nouveau mot de passe</label><PasswordInput id="confirm-password" autoComplete="new-password" className="input-field" required value={confirmPassword} onChange={e => setConfirm(e.target.value)} /></div>
      <button className="btn-urbanet-primary" disabled={saving} type="submit">{saving ? 'Enregistrement...' : 'Modifier le mot de passe'}</button>
    </form>
  </section>;
}
