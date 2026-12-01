import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import PasswordInput from '../components/PasswordInput';
import { startPasswordReset, verifyGoogleCode, completePasswordReset } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const { logout } = useAuth();
  const [step, setStep] = useState('email');
  const [email, setEmail] = useState('');
  const [challengeId, setChallengeId] = useState('');
  const [code, setCode] = useState('');
  const [ticket, setTicket] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      if (step === 'email') {
        const result = await startPasswordReset(email.trim());
        setChallengeId(result.challengeId);
        setCode('');
        setStep('code');
      } else if (step === 'code') {
        const result = await verifyGoogleCode(challengeId, code);
        setTicket(result.ticket);
        setCode('');
        setStep('password');
      } else {
        if (password !== confirmation) throw new Error('Les mots de passe ne correspondent pas.');
        await completePasswordReset(ticket, password, confirmation);
        logout();
        navigate('/login', { replace: true, state: { successMessage: 'Mot de passe modifié. Vous pouvez vous connecter.' } });
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return <div className="auth-container"><div className="auth-card">
    <Link to="/login" className="back-link">← Retour à la connexion</Link>
    <div className="auth-header">
      <Link to="/" className="urbanet-logo auth-logo-center">
        <div className="urbanet-logo-badge" /><span className="urbanet-logo-title">Urbanet</span>
      </Link>
      <h1 className="auth-title">Mot de passe oublié</h1>
    </div>
    {error && <div role="alert" className="auth-alert auth-alert-error">{error}</div>}
    <form className="auth-form" onSubmit={submit}>
      {step === 'email' && <div className="form-group">
        <label htmlFor="reset-email">Adresse e-mail</label>
        <input id="reset-email" className="auth-input" type="email" required autoComplete="email"
          value={email} onChange={event => setEmail(event.target.value)} />
      </div>}
      {step === 'code' && <>
        <p>Si un compte avec mot de passe existe pour {email}, un code de vérification lui a été envoyé. Patientez une minute avant de demander un nouveau code.</p>
        <div className="form-group">
          <label htmlFor="reset-code">Code de vérification</label>
          <input id="reset-code" className="auth-input" required autoFocus inputMode="numeric"
            autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6}
            value={code} onChange={event => setCode(event.target.value)} />
        </div>
        <button type="button" disabled={busy} onClick={() => { setStep('email'); setCode(''); setError(''); }}>
          Modifier l’adresse ou demander un nouveau code
        </button>
      </>}
      {step === 'password' && <>
        <div className="form-group">
          <label htmlFor="reset-password">Nouveau mot de passe (8 caractères minimum)</label>
          <PasswordInput id="reset-password" className="auth-input" required minLength={8}
            autoComplete="new-password" value={password} onChange={event => setPassword(event.target.value)} />
        </div>
        <div className="form-group">
          <label htmlFor="reset-confirm">Confirmer le nouveau mot de passe</label>
          <PasswordInput id="reset-confirm" className="auth-input" required autoComplete="new-password"
            value={confirmation} onChange={event => setConfirmation(event.target.value)} />
        </div>
      </>}
      <button className="auth-btn" disabled={busy}>
        {busy ? 'Veuillez patienter…' : step === 'email' ? 'Envoyer le code' : step === 'code' ? 'Valider le code' : 'Modifier le mot de passe'}
      </button>
    </form>
  </div></div>;
}
