import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import Header from '../components/Header';
import Footer from '../components/Footer';
import { useAuth } from '../context/AuthContext';
import { sendSupportMessage } from '../services/api';

function Layout({ title, children }) {
  return <div className="urbanet-app-root"><Header/><main className="support-page"><div className="support-page-card"><h1>{title}</h1>{children}</div></main><Footer/></div>;
}

export function HelpPage() {
  return <Layout title="Comment pouvons-nous vous aider ?"><p>Retrouvez les réponses aux questions fréquentes sur Urbanet.</p>
    <section><h2>Publier une annonce</h2><p>Connectez-vous, ouvrez « Mon espace », puis choisissez « Ajouter un bien » ou « Ajouter une résidence ». La vérification de votre compte peut être nécessaire.</p></section>
    <section><h2>Réserver une visite</h2><p>Depuis la page d’un bien, choisissez un créneau disponible et confirmez votre demande. Vous pouvez suivre vos réservations dans votre espace.</p></section>
    <section><h2>Gérer votre compte</h2><p>Votre profil vous permet de modifier vos informations et de gérer les options de sécurité de votre compte.</p></section>
    <p>Vous avez besoin d’aide supplémentaire ? <Link to="/contact">Contactez le support</Link>.</p>
  </Layout>;
}

export function AboutPage() {
  return <Layout title="À propos d’Urbanet"><p>Urbanet est une plateforme immobilière qui permet de consulter et de publier des annonces de biens et de résidences au Maroc.</p><p>Clients et agences peuvent gérer leurs annonces, organiser des visites et échanger via la messagerie.</p><p>Une question ? <Link to="/aide">Consultez notre aide</Link> ou <Link to="/contact">contactez le support</Link>.</p></Layout>;
}

export function ContactPage() {
  const { user } = useAuth();
  const [subject, setSubject] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const canSend = ['CLIENT', 'PROFESSIONAL', 'AGENCE', 'AGENCY'].includes(String(user?.role || '').toUpperCase());
  const submit = async event => {
    event.preventDefault();
    if (!subject.trim() || !message.trim() || busy) return;
    setBusy(true); setError(''); setStatus('');
    try { await sendSupportMessage(subject.trim(), message.trim()); setSubject(''); setMessage(''); setStatus('Votre message a été envoyé au support.'); }
    catch { setError('Impossible d’envoyer votre message. Veuillez réessayer.'); }
    finally { setBusy(false); }
  };
  return <Layout title="Contacter le support"><p>Décrivez votre question ou votre réclamation. Votre message sera transmis à l’administration Urbanet.</p>
    {!user?.id ? <p>Pour nous contacter, <Link to="/login" state={{ from: '/contact' }}>connectez-vous à votre compte</Link>.</p> : !canSend ? <p>Ce formulaire est réservé aux comptes clients et agences.</p> :
    <form className="support-form" onSubmit={submit}>
      <p>Compte : <strong>{user.email}</strong></p>
      <label htmlFor="support-subject">Sujet</label><input id="support-subject" value={subject} onChange={e => setSubject(e.target.value)} maxLength={150} required />
      <label htmlFor="support-message">Votre message</label><textarea id="support-message" value={message} onChange={e => setMessage(e.target.value)} maxLength={5000} rows={7} required />
      {error && <p role="alert" className="support-error">{error}</p>}{status && <p role="status" className="support-success">{status}</p>}
      <button type="submit" className="urbanet-btn-primary" disabled={busy}>{busy ? 'Envoi en cours…' : 'Envoyer au support'}</button>
    </form>}
  </Layout>;
}

export function TermsPage() {
  return <Layout title="Conditions d’utilisation">
    <section><h2>Utilisation de la plateforme</h2><p>Urbanet permet de consulter et de publier des annonces immobilières et de demander des visites. Les utilisateurs s’engagent à fournir des informations exactes et à utiliser la plateforme de manière respectueuse.</p></section>
    <section><h2>Comptes et annonces</h2><p>Chaque utilisateur est responsable de la sécurité de son compte et du contenu qu’il publie. Les annonces doivent décrire fidèlement les biens et respecter les règles de la plateforme.</p></section>
    <section><h2>Modération et support</h2><p>Les contenus et comportements signalés peuvent être examinés par l’administration. Pour toute question, utilisez la page <Link to="/contact">Contacter le support</Link>.</p></section>
  </Layout>;
}
