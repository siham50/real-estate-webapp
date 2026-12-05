import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Header from '../components/Header';
import Footer from '../components/Footer';
import PropertyCard from '../components/PropertyCard';
import ResidenceCard from '../components/ResidenceCard';
import { useAuth } from '../context/AuthContext';
import { getPublicProfile, getAllProperties, getAllResidences, getReviewsByTargetUser, reportPublicProfile } from '../services/api';
import { getImageUrl } from '../utils/imageUtils';

function accountAge(createdAt) {
  if (!createdAt) return null;
  const start = new Date(createdAt);
  const now = new Date();
  if (Number.isNaN(start.getTime())) return null;
  let months = (now.getFullYear() - start.getFullYear()) * 12 + now.getMonth() - start.getMonth();
  if (now.getDate() < start.getDate()) months--;
  if (months < 1) {
    const today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
    const joined = Date.UTC(start.getFullYear(), start.getMonth(), start.getDate());
    const days = Math.floor((today - joined) / 86400000);
    return days <= 0 ? 'Membre depuis aujourd’hui' : `Membre depuis ${days} ${days === 1 ? 'jour' : 'jours'}`;
  }
  const years = Math.floor(months / 12);
  const remainingMonths = months % 12;
  const parts = [];
  if (years) parts.push(`${years} ${years === 1 ? 'an' : 'ans'}`);
  if (remainingMonths) parts.push(`${remainingMonths} mois`);
  return `Membre depuis ${parts.join(' et ')}`;
}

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
  const [reviews, setReviews] = useState([]);
  const [reviewsLoading, setReviewsLoading] = useState(true);
  const [reviewsError, setReviewsError] = useState(false);
  useEffect(() => {
    let active = true; setData(null); setError('');
    Promise.all([getPublicProfile(id), getAllProperties(), getAllResidences()])
      .then(([profile, properties, residences]) => { if (active) setData({ profile, properties: properties.filter(p => String(p.owner?.id) === id), residences: residences.filter(r => String(r.owner?.id) === id) }); })
      .catch(() => { if (active) setError('Impossible de charger ce profil.'); });
    return () => { active = false; };
  }, [id]);
  useEffect(() => {
    let active = true;
    setReviews([]); setReviewsLoading(true); setReviewsError(false);
    getReviewsByTargetUser(id).then(result => { if (active) setReviews(Array.isArray(result) ? result : []); })
      .catch(() => { if (active) setReviewsError(true); })
      .finally(() => { if (active) setReviewsLoading(false); });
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
      <section className="public-profile-header"><div className="public-profile-avatar">{p.profileImageUrl ? <img src={getImageUrl(p.profileImageUrl)} alt="" /> : (p.companyName || p.firstName || '?').charAt(0).toUpperCase()}</div><div><h1>{p.companyName || `${p.firstName} ${p.lastName}`}</h1><p>{p.role === 'PROFESSIONAL' ? 'Agence immobilière' : 'Particulier'} {p.verified && <span className="public-profile-badge">✓ Vérifié Urbanet</span>}</p>{accountAge(p.createdAt) && <p>{accountAge(p.createdAt)}</p>}<p>{p.reviewCount ? `Moyenne des biens : ${Number(p.averageRating).toFixed(1)} / 5 · ${p.reviewCount} avis` : 'Aucun avis sur les biens'}</p></div>
        {user?.role === 'CLIENT' && String(user.id) !== id && <button className="agency-btn-cancel" onClick={() => { setNotice(''); setReporting(true); }}>Signaler ce profil</button>}
      </section>
      {p.bio && <section className="public-profile-bio"><h2>À propos</h2><p>{p.bio}</p></section>}
      {notice && !reporting && <p role="status">{notice}</p>}
      {reporting && <div className="agency-modal-overlay"><div className="agency-modal-card" role="dialog" aria-modal="true" aria-labelledby="profile-report-title"><form className="agency-modal-form" onSubmit={submit}><h2 id="profile-report-title">Signaler ce profil</h2><label htmlFor="profile-report-reason">Motif du signalement</label><textarea id="profile-report-reason" className="agency-input" value={reason} onChange={e => setReason(e.target.value)} maxLength={2000} required/>{notice && <p role="alert">{notice}</p>}<div className="agency-modal-actions"><button type="button" className="agency-btn-cancel" onClick={() => setReporting(false)} disabled={busy}>Annuler</button><button className="agency-btn-submit" disabled={busy || !reason.trim()}>Envoyer</button></div></form></div></div>}
      <section className="public-listings-section"><div className="public-listings-heading"><div><h2>Biens publiés</h2><p>Découvrez les biens disponibles de ce profil.</p></div><span>{data.properties.length}</span></div>{data.properties.length ? <div className="urbanet-properties-grid">{data.properties.map(item => <PropertyCard key={item.id} property={item}/>)}</div> : <p className="public-listings-empty">Aucun bien disponible pour le moment.</p>}</section>
      <section className="public-listings-section"><div className="public-listings-heading"><div><h2>Résidences publiées</h2><p>Découvrez les résidences disponibles de ce profil.</p></div><span>{data.residences.length}</span></div>{data.residences.length ? <div className="urbanet-properties-grid">{data.residences.map(item => <ResidenceCard key={item.id} residence={item} onSelect={setSelectedResidence}/>)}</div> : <p className="public-listings-empty">Aucune résidence disponible pour le moment.</p>}</section>
      {selectedResidence && <div className="agency-modal-overlay"><div className="agency-modal-card public-residence-details" role="dialog" aria-modal="true" aria-labelledby="public-residence-title"><div className="agency-modal-header"><h2 id="public-residence-title">{selectedResidence.name}</h2><button type="button" className="agency-modal-close" onClick={() => setSelectedResidence(null)} aria-label="Fermer">×</button></div><div className="agency-modal-form"><p>{[selectedResidence.address, selectedResidence.city].filter(Boolean).join(', ')}</p><p>{selectedResidence.description}</p><div className="public-residence-images">{(selectedResidence.images || []).map((image, index) => <img key={index} src={getImageUrl(typeof image === 'string' ? image : image.imageUrl)} alt={`Photo ${index + 1} de ${selectedResidence.name}`} />)}</div></div></div></div>}
      <section className="public-listings-section" aria-labelledby="public-reviews-title">
        <div className="public-listings-heading"><div><h2 id="public-reviews-title">Avis reçus sur les biens</h2><p>Retours laissés après les visites, associés à chaque bien.</p></div>{!reviewsLoading && !reviewsError && <span>{reviews.length}</span>}</div>
        {reviewsLoading ? <p className="public-listings-empty">Chargement des avis…</p> : reviewsError ? <p className="public-listings-empty" role="alert">Impossible de charger les avis pour le moment.</p> : !reviews.length ? <p className="public-listings-empty">Aucun avis pour le moment.</p> : <div className="public-profile-reviews">{reviews.map(review => {
          const visibleProperty = data.properties.some(property => String(property.id) === String(review.propertyId));
          const author = review.clientFirstName || review.client?.firstName || 'Client';
          return <article className="public-profile-review" key={review.id}>
            <div className="public-profile-review-heading"><div className="public-review-author"><span className="public-review-avatar" aria-hidden="true">{author.charAt(0).toUpperCase()}</span><div><strong>{author}</strong><span className="public-review-author-label">Avis après visite</span></div></div><span className="public-review-rating" aria-label={`Note : ${review.rating} sur 5`}><span aria-hidden="true">★</span> {review.rating} <span className="public-review-rating-total">/ 5</span></span></div>
            <p className="public-profile-review-property"><span>Bien visité</span> {visibleProperty ? <Link to={`/properties/${review.propertyId}`}>{review.propertyTitle || 'Voir le bien'}</Link> : review.propertyTitle || 'Annonce indisponible'}</p>
            <p className="public-profile-review-comment">{review.comment || 'Note sans commentaire.'}</p>
          </article>;
        })}</div>}
      </section>
    </>}
  </div></main><Footer/></div>;
}
