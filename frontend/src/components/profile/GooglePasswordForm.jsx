import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import GoogleAccountButton from '../GoogleAccountButton';
import PasswordInput from '../PasswordInput';
import { useAuth } from '../../context/AuthContext';
import { passwordNonce, startGooglePassword, verifyGoogleCode, saveGooglePassword } from '../../services/api';

export default function GooglePasswordForm() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [nonce, setNonce] = useState('');
  const [challenge, setChallenge] = useState(null);
  const [ticket, setTicket] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const title = user.passwordConfigured ? 'Modifier le mot de passe' : 'Créer un mot de passe';

  async function run(action) {
    if (busy) return;
    setBusy(true);
    setError('');
    try { await action(); } catch (err) { setError(err.message); } finally { setBusy(false); }
  }

  function submit(event) {
    event.preventDefault();
    run(async () => {
      if (!ticket) {
        setTicket((await verifyGoogleCode(challenge.challengeId, code)).ticket);
        return;
      }
      if (password !== confirmation) throw new Error('Les mots de passe ne correspondent pas.');
      await saveGooglePassword({ ticket, password, confirmation });
      logout();
      navigate('/login', { replace: true, state: { successMessage: 'Mot de passe enregistré. Veuillez vous reconnecter.' } });
    });
  }

  return <section>
    {!nonce ? <button type="button" className="btn-urbanet-primary" disabled={busy}
      onClick={() => run(async () => setNonce((await passwordNonce()).nonce))}>{title}</button> : <>
      <h3>{title}</h3>
      {!challenge ? <>
        <p>Confirmez votre identité avec le compte Google associé à votre profil.</p>
        <GoogleAccountButton nonce={nonce} onCredential={credential => run(async () => setChallenge(await startGooglePassword(credential)))} />
      </> : <form className="auth-form" onSubmit={submit}>
        {ticket ? <>
          <label htmlFor="google-new-password">Nouveau mot de passe (8 caractères minimum)</label>
          <PasswordInput className="auth-input" id="google-new-password" required minLength={8} autoComplete="new-password" value={password} onChange={e => setPassword(e.target.value)} />
          <label htmlFor="google-confirm-password">Confirmer le nouveau mot de passe</label>
          <PasswordInput className="auth-input" id="google-confirm-password" required autoComplete="new-password" value={confirmation} onChange={e => setConfirmation(e.target.value)} />
        </> : <>
          <label htmlFor="profile-code">Code envoyé à {challenge.email}</label>
          <input id="profile-code" className="auth-input" required pattern="[0-9]{6}" maxLength={6}
            inputMode="numeric" autoComplete="one-time-code" value={code} onChange={e => setCode(e.target.value)} />
        </>}
        <button disabled={busy} className="btn-urbanet-primary">{ticket ? 'Enregistrer et se reconnecter' : 'Valider le code'}</button>
      </form>}
      <button type="button" disabled={busy} onClick={() => {
        setNonce(''); setChallenge(null); setTicket(''); setCode(''); setPassword(''); setConfirmation(''); setError('');
      }}>Annuler</button>
    </>}
    {error && <p role="alert">{error}</p>}
  </section>;
}
