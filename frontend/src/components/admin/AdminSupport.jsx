import React, { useEffect, useState } from 'react';
import { getSupportMessages } from '../../services/api';

export default function AdminSupport() {
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const load = async () => { setLoading(true); setError(''); try { setMessages(await getSupportMessages()); } catch { setError('Impossible de charger les messages de support.'); } finally { setLoading(false); } };
  useEffect(() => { load(); }, []);
  return <div><div className="admin-view-header"><div><h2 className="admin-view-title">Messages de support</h2><p>Consultez les questions et réclamations envoyées par les utilisateurs.</p></div></div>
    <button type="button" className="agency-btn-cancel" onClick={load} disabled={loading}>Actualiser</button>
    {error && <p role="alert" className="support-error">{error}</p>}
    {loading ? <p>Chargement…</p> : !error && messages.length === 0 ? <p>Aucun message de support pour le moment.</p> : <div className="support-message-list">{messages.map(item => <article className="support-message" key={item.id}><div><h3>{item.subject}</h3><time dateTime={item.createdAt}>{new Date(item.createdAt).toLocaleString('fr-FR')}</time></div><p><strong>De : </strong>{item.senderEmail}</p><p className="support-message-body">{item.message}</p><a href={`mailto:${encodeURIComponent(item.senderEmail)}?subject=${encodeURIComponent(`Re: ${item.subject}`)}`}>Répondre par e-mail</a></article>)}</div>}
  </div>;
}
