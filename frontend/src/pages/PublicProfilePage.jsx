import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Header from '../components/Header';
import Footer from '../components/Footer';
import PropertyCard from '../components/PropertyCard';
import ResidenceCard from '../components/ResidenceCard';
import { useAuth } from '../context/AuthContext';
import { getPublicProfile, getAllProperties, getAllResidences, getReviewsByTargetUser, reportPublicProfile } from '../services/api';
import { getImageUrl } from '../utils/imageUtils';

export default function PublicProfilePage() {
  const { id } = useParams();
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [reporting, setReporting] = useState(false);
  const [reason, setReason] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const [selectedResidence, setSelectedResidence] = useState(null);
  useEffect(() => {
    let active = true; setData(null); setError('');
    Promise.all([getPublicProfile(id), getAllProperties(), getAllResidences(), getReviewsByTargetUser(id)])
      .then(([profile, properties, residences, reviews]) => { if (active) setData({ profile, properties: properties.filter(p => String(p.owner?.id) === id), residences: residences.filter(r => String(r.owner?.id) === id), reviews }); })
      .catch(() => { if (active) setError('Impossible de charger ce profil.'); });
    return () => { active = false; };
  }, [id]);
  const submit = async e => {
    e.preventDefault(); setBusy(true); setNotice('');
    try { await reportPublicProfile(Number(id), reason.trim()); setReporting(false); setReason(''); setNotice('Votre signalement a été transmis.'); }
    catch (err) { setNotice(err.response?.data?.message || 'Impossible d’envoyer le signalement.'); }
    finally { setBusy(false); }
  };
  const p = data?.profile;
  return <div className="urbanet-app-root"><Header/><main className="profile-page-main"><div className="urbanet-container public-profile">
    {error ? <p role="alert">{error}</p> : !data ? <p>Chargement du profil…</p> : <>
      {p.bannerImageUrl && <div className="public-profile-banner"><img src={getImageUrl(p.bannerImageUrl)} alt="" /></div>}
      <section className="public-profile-header"><div className="public-profile-avatar">{p.profileImageUrl ? <img src={getImageUrl(p.profileImageUrl)} alt="" /> : (p.companyName || p.firstName || '?').charAt(0).toUpperCase()}</div><div><h1>{p.companyName || `${p.firstName} ${p.lastName}`}</h1><p>{p.role === 'PROFESSIONAL' ? 'Agence immobilière' : 'Particulier'} {p.verified && <span className="public-profile-badge">✓ Vérifié Urbanet</span>}</p><p>{p.reviewCount ? `${Number(p.averageRating).toFixed(1)} / 5 · ${p.reviewCount} avis` : 'Aucun avis'}</p></div>
        {user?.role === 'CLIENT' && String(user.id) !== id && <button className="agency-btn-cancel" onClick={() => { setNotice(''); setReporting(true); }}>Signaler ce profil</button>}
      </section>
      {notice && !reporting && <p role="status">{notice}</p>}
      {reporting && <div className="agency-modal-overlay"><div className="agency-modal-card" role="dialog" aria-modal="true" aria-labelledby="profile-report-title"><form className="agency-modal-form" onSubmit={submit}><h2 id="profile-report-title">Signaler ce profil</h2><label htmlFor="profile-report-reason">Motif du signalement</label><textarea id="profile-report-reason" className="agency-input" value={reason} onChange={e => setReason(e.target.value)} maxLength={2000} required/>{notice && <p role="alert">{notice}</p>}<div className="agency-modal-actions"><button type="button" className="agency-btn-cancel" onClick={() => setReporting(false)} disabled={busy}>Annuler</button><button className="agency-btn-submit" disabled={busy || !reason.trim()}>Envoyer</button></div></form></div></div>}
      <h2>Biens publiés</h2>{data.properties.length ? <div className="urbanet-properties-grid">{data.properties.map(item => <PropertyCard key={item.id} property={item}/>)}</div> : <p>Aucun bien disponible.</p>}
      <h2>Résidences publiées</h2>{data.residences.length ? <div className="urbanet-properties-grid">{data.residences.map(item => <ResidenceCard key={item.id} residence={item} onSelect={setSelectedResidence}/>)}</div> : <p>Aucune résidence disponible.</p>}
      {selectedResidence && <div className="agency-modal-overlay"><div className="agency-modal-card public-residence-details" role="dialog" aria-modal="true" aria-labelledby="public-residence-title"><div className="agency-modal-header"><h2 id="public-residence-title">{selectedResidence.name}</h2><button type="button" className="agency-modal-close" onClick={() => setSelectedResidence(null)} aria-label="Fermer">×</button></div><div className="agency-modal-form"><p>{[selectedResidence.address, selectedResidence.city].filter(Boolean).join(', ')}</p><p>{selectedResidence.description}</p><div className="public-residence-images">{(selectedResidence.images || []).map((image, index) => <img key={index} src={getImageUrl(typeof image === 'string' ? image : image.imageUrl)} alt={`Photo ${index + 1} de ${selectedResidence.name}`} />)}</div></div></div></div>}
      <h2>Avis reçus</h2>{data.reviews.length ? <div className="public-profile-reviews">{data.reviews.map(review => <article key={review.id}><strong>{review.clientFirstName || review.client?.firstName || 'Client'} · {review.rating}/5</strong>{review.propertyTitle && <p>Bien : {review.propertyTitle}</p>}<p>{review.comment || 'Note sans commentaire.'}</p></article>)}</div> : <p>Aucun avis pour le moment.</p>}
      <p><Link to="/properties">Voir les annonces</Link></p>
    </>}
  </div></main><Footer/></div>;
}
