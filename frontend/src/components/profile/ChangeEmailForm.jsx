import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import GoogleAccountButton from '../GoogleAccountButton';
import PasswordInput from '../PasswordInput';
import { passwordNonce, confirmEmailOwner, startGoogleEmailOwner, completeGoogleEmailOwner, startEmailChange, verifyGoogleCode, completeEmailChange } from '../../services/api';

export default function ChangeEmailForm({ onActiveChange = () => {} }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [step, setStep] = useState('closed');
  const [nonce, setNonce] = useState('');
  const [proof, setProof] = useState(null);
  const [method, setMethod] = useState('LOCAL');
  const [currentPassword, setCurrentPassword] = useState('');
  const [email, setEmail] = useState('');
  const [challenge, setChallenge] = useState(null);
  const [code, setCode] = useState('');
  const [ticket, setTicket] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const needsPassword = user.googleAccount && !user.passwordConfigured && method === 'LOCAL';

  async function run(action) {
    if (busy) return;
    setBusy(true);
    setError('');
    try { await action(); } catch (err) { setError(err.message); } finally { setBusy(false); }
  }

  function close() {
    onActiveChange(false);
    setStep('closed'); setNonce(''); setProof(null); setMethod('LOCAL');
    setCurrentPassword(''); setEmail(''); setCode(''); setTicket('');
    setPassword(''); setConfirmation(''); setChallenge(null); setError('');
  }

  async function confirmOwner(data) {
    const result = await confirmEmailOwner(data);
    setCurrentPassword('');
    setProof(result);
    setStep('target');
  }

  async function beginTarget(data) {
    const result = await startEmailChange({ proof: proof.proof, ...data });
    setChallenge(result);
    setStep('code');
  }

  async function finish(verifiedTicket) {
    await completeEmailChange({ ticket: verifiedTicket, password, confirmation });
    logout();
    navigate('/login', { replace: true, state: { successMessage: 'Adresse e-mail modifiée. Veuillez vous reconnecter.' } });
  }

  return <section style={{ marginTop: 28 }}>
    {step === 'closed' ? <button type="button" className="btn-urbanet-primary" disabled={busy}
      onClick={() => run(async () => {
        if (user.googleAccount) setNonce((await passwordNonce()).nonce);
        onActiveChange(true);
        setStep('owner');
      })}>Modifier l’adresse e-mail</button> : <>
      <h3>Modifier votre adresse e-mail</h3>
      <p>Adresse actuelle · {user.email}</p>
      {step === 'owner' && (user.googleAccount ? <>
        <p>Confirmez votre identité avec votre compte Google actuel.</p>
        <GoogleAccountButton nonce={nonce} onCredential={credential => run(async () => {
          setChallenge(await startGoogleEmailOwner(credential));
          setStep('owner-code');
        })} />
      </> : <form className="profile-form" onSubmit={event => {
        event.preventDefault();
        run(() => confirmOwner({ password: currentPassword }));
      }}>
        <label htmlFor="email-current-password">Mot de passe actuel</label>
        <PasswordInput id="email-current-password" className="input-field" required autoComplete="current-password"
          value={currentPassword} onChange={event => setCurrentPassword(event.target.value)} />
        <button className="btn-urbanet-primary" disabled={busy}>Continuer</button>
      </form>)}
      {step === 'owner-code' && <form className="profile-form" onSubmit={event => {
        event.preventDefault();
        run(async () => {
          const result = await verifyGoogleCode(challenge.challengeId, code);
          setTicket(result.ticket);
          setCode('');
          setStep('owner-confirm');
        });
      }}>
        <label htmlFor="email-owner-code">Code envoyé à votre adresse actuelle {challenge.email}</label>
        <input id="email-owner-code" className="input-field" required inputMode="numeric" autoComplete="one-time-code"
          pattern="[0-9]{6}" maxLength={6} value={code} onChange={event => setCode(event.target.value)} />
        <button className="btn-urbanet-primary" disabled={busy}>Valider le code</button>
      </form>}
      {step === 'owner-confirm' && <button type="button" className="btn-urbanet-primary" disabled={busy}
        onClick={() => run(async () => {
          setProof(await completeGoogleEmailOwner(ticket));
          setTicket('');
          setStep('target');
        })}>Continuer</button>}
      {step === 'target' && <>
        <p>Choisissez votre nouvelle méthode de connexion.</p>
        <label><input type="radio" name="email-method" checked={method === 'LOCAL'} onChange={() => setMethod('LOCAL')} /> Adresse e-mail et mot de passe</label>
        <br />
        <label><input type="radio" name="email-method" checked={method === 'GOOGLE'} onChange={() => setMethod('GOOGLE')} /> Compte Google</label>
        {method === 'GOOGLE' ? <GoogleAccountButton nonce={proof.nonce} onCredential={credential => run(() => beginTarget({ credential }))} />
          : <form className="profile-form" onSubmit={event => { event.preventDefault(); run(() => beginTarget({ email: email.trim() })); }}>
            <label htmlFor="new-email">Nouvelle adresse e-mail</label>
            <input id="new-email" className="input-field" type="email" required value={email} onChange={event => setEmail(event.target.value)} />
            <button className="btn-urbanet-primary" disabled={busy}>Envoyer le code</button>
          </form>}
      </>}
      {step === 'code' && <form className="profile-form" onSubmit={event => {
        event.preventDefault();
        run(async () => {
          const result = await verifyGoogleCode(challenge.challengeId, code);
          setTicket(result.ticket);
          setStep(needsPassword ? 'password' : 'finish');
        });
      }}>
        <label htmlFor="email-change-code">Code envoyé à {challenge.email}</label>
        <input id="email-change-code" className="input-field" required inputMode="numeric" autoComplete="one-time-code"
          pattern="[0-9]{6}" maxLength={6} value={code} onChange={event => setCode(event.target.value)} />
        <button className="btn-urbanet-primary" disabled={busy}>Valider le code</button>
      </form>}
      {step === 'finish' && <button type="button" className="btn-urbanet-primary" disabled={busy}
        onClick={() => run(() => finish(ticket))}>Confirmer la modification et se reconnecter</button>}
      {step === 'password' && <form className="profile-form" onSubmit={event => {
        event.preventDefault();
        run(() => finish(ticket));
      }}>
        <label htmlFor="email-new-password">Créer un mot de passe (8 caractères minimum)</label>
        <PasswordInput id="email-new-password" className="input-field" required minLength={8}
          autoComplete="new-password" value={password} onChange={event => setPassword(event.target.value)} />
        <label htmlFor="email-confirm-password">Confirmer le mot de passe</label>
        <PasswordInput id="email-confirm-password" className="input-field" required autoComplete="new-password"
          value={confirmation} onChange={event => setConfirmation(event.target.value)} />
        <button className="btn-urbanet-primary" disabled={busy}>Enregistrer et se reconnecter</button>
      </form>}
      <button type="button" disabled={busy} onClick={close}>Annuler</button>
    </>}
    {error && <p role="alert">{error}</p>}
  </section>;
}
