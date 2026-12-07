import React, { useEffect, useState } from 'react';
import { getMyDocuments, getMyDocument } from '../../services/api';
import DetailIcon from '../property/DetailIcon';

export default function MyDocuments({ refreshKey }) {
  const [groups, setGroups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [viewer, setViewer] = useState(null);
  const [opening, setOpening] = useState('');

  useEffect(() => {
    let mounted = true;
    getMyDocuments().then(data => { if (mounted) setGroups(data); })
      .catch(() => { if (mounted) setError('Impossible de charger vos documents.'); })
      .finally(() => { if (mounted) setLoading(false); });
    return () => { mounted = false; };
  }, [refreshKey]);
  useEffect(() => () => { if (viewer) URL.revokeObjectURL(viewer.url); }, [viewer]);

  const open = async (group, index) => {
    const key = `${group.type}-${group.listingId}-${index}`;
    setOpening(key);
    setError('');
    try {
      const blob = await getMyDocument(group.type, group.listingId, index);
      if (!['application/pdf', 'image/jpeg', 'image/png', 'image/webp'].includes(blob.type)) throw new Error('format');
      setViewer({ url: URL.createObjectURL(blob), type: blob.type, title: `${group.title} — document ${index + 1}` });
    } catch {
      setError('Ce document ne peut pas être affiché ou son fichier est introuvable.');
    } finally { setOpening(''); }
  };

  return <section className="profile-card my-documents">
    <div className="profile-card-header"><div className="card-icon-badge"><DetailIcon name="file" size={20} /></div><div><h2 className="card-section-title">Mes documents transmis</h2><p className="card-section-desc">Consultez les documents associés à votre compte et à vos annonces.</p></div></div>
    {error && <p className="agency-alert-error" role="alert">{error}</p>}
    {loading ? <p>Chargement des documents…</p> : groups.length === 0 ? <p className="my-documents-empty">Aucun document transmis pour le moment.</p> :
      <div className="my-documents-groups">{groups.map(group => <div className="my-documents-group" key={`${group.type}-${group.listingId}`}><h3>{group.title}</h3><div className="my-documents-list">{Array.from({ length: group.count }, (_, index) => {
        const key = `${group.type}-${group.listingId}-${index}`;
        return <button type="button" key={key} disabled={Boolean(opening)} onClick={() => open(group, index)}><DetailIcon name="file" size={18} /><span>Document {index + 1}</span><span>{opening === key ? 'Chargement…' : 'Consulter'}</span></button>;
      })}</div></div>)}</div>}
    {viewer && <div className="my-document-overlay" onClick={() => setViewer(null)}><div role="dialog" aria-modal="true" aria-label={viewer.title} className="my-document-dialog" onClick={e => e.stopPropagation()}><div className="my-document-header"><strong>{viewer.title}</strong><button type="button" onClick={() => setViewer(null)} aria-label="Fermer">Fermer</button></div>{viewer.type === 'application/pdf' ? <iframe title={viewer.title} src={viewer.url} /> : <img src={viewer.url} alt={viewer.title} />}</div></div>}
  </section>;
}
