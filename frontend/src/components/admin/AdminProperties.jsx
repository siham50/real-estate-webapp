import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { getAllPropertiesAdmin, getAllResidencesAdmin, getModerationActions, showPropertyAdmin, toggleResidenceAvailabilityAdmin, moderateListing } from '../../services/api';
import { getImageUrl } from '../../utils/imageUtils';
import ModerationReasonModal from './ModerationReasonModal';

const AdminProperties = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const [selected, setSelected] = useState(null);
  const [moderation, setModeration] = useState(null);
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filterStatus, setFilterStatus] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [actionLoading, setActionLoading] = useState(null);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const fetchProperties = async () => {
    setLoading(true);
    try {
      const [data, residences, actions] = await Promise.all([getAllPropertiesAdmin(), getAllResidencesAdmin(), getModerationActions()]);
      const latest = new Map();
      for (const action of actions) {
        const key = `${action.targetType}-${action.targetId}`;
        if (!latest.has(key)) latest.set(key, action);
      }
      const listings = [
        ...(Array.isArray(data) ? data.map(p => ({ ...p, listingType: 'property' })) : []),
        ...(Array.isArray(residences) ? residences.map(r => ({ ...r, title: r.name, listingType: 'residence' })) : []),
      ].map(p => {
        const action = latest.get(`${p.listingType.toUpperCase()}-${p.id}`);
        return { ...p, moderationReason: !p.isAvailable && action?.action === 'HIDE' ? action.reason : null };
      });
      const existing = new Set(listings.map(p => `${p.listingType.toUpperCase()}-${p.id}`));
      for (const [key, action] of latest) {
        if ((action.targetType === 'PROPERTY' || action.targetType === 'RESIDENCE') && action.action === 'DELETE' && !existing.has(key)) {
          listings.push({ id: action.targetId, title: action.targetName || `Annonce #${action.targetId} (nom indisponible)`, listingType: action.targetType.toLowerCase(), isDeleted: true, permanentlyDeleted: true, moderationReason: action.reason });
        }
      }
      setProperties(listings);
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err.message || 'Erreur lors du chargement des annonces.',
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProperties();
  }, []);

  useEffect(() => {
    if (loading || !searchParams.get('id')) return;
    const target = properties.find(p => String(p.id) === searchParams.get('id') && p.listingType === searchParams.get('type'));
    if (target) {
      setFilterStatus('ALL');
      setSearchQuery('');
      setSelected(target);
    } else {
      setFeedback({ type: 'error', message: "L'annonce signalée est introuvable ou a été supprimée définitivement." });
    }
    setSearchParams({}, { replace: true });
  }, [loading, properties, searchParams, setSearchParams]);

  const handleToggle = async (listing) => {
    const { id, listingType } = listing;
    setActionLoading(`${listingType}-${id}`);
    setFeedback({ type: '', message: '' });
    try {
      if (listingType === 'residence') await toggleResidenceAvailabilityAdmin(id);
      else await showPropertyAdmin(id);
      setFeedback({
        type: 'success',
        message: `La visibilité ${listingType === 'residence' ? 'de la résidence' : 'du bien'} #${id} a été modifiée avec succès.`,
      });
      // Recharger la liste comme demandé
      await fetchProperties();
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err.message || 'Erreur lors de la modification de visibilité.',
      });
    } finally {
      setActionLoading(null);
    }
  };

  const handleModeration = async (listing, action, reason) => {
    const { id, listingType } = listing;
    setActionLoading(`${listingType}-${id}`);
    setFeedback({ type: '', message: '' });
    try {
      await moderateListing(listingType, id, action, reason);
      setFeedback({
        type: 'success',
        message: action === 'hide' ? `L'annonce #${id} a été masquée.` : `L'annonce #${id} a été supprimée définitivement.`,
      });
      // Recharger la liste comme demandé
      await fetchProperties();
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err.message || 'Erreur lors de la suppression définitive.',
      });
    } finally {
      setActionLoading(null);
    }
  };

  const filteredProperties = properties.filter((p) => {
    // Filtre statut
    if (filterStatus === 'AVAILABLE' && (!p.isAvailable || p.isDeleted)) return false;
    if (filterStatus === 'HIDDEN' && (p.isAvailable || p.isDeleted)) return false;
    if (filterStatus === 'DELETED' && !p.isDeleted) return false;

    // Filtre recherche par titre, ville ou propriétaire
    if (searchQuery.trim() !== '') {
      const q = searchQuery.toLowerCase();
      const title = (p.title || '').toLowerCase();
      const city = (p.city || '').toLowerCase();
      const owner = `${p.owner?.firstName || ''} ${p.owner?.lastName || ''}`.toLowerCase();
      return title.includes(q) || city.includes(q) || owner.includes(q);
    }

    return true;
  });

  const countTotal = properties.length;
  const countAvailable = properties.filter((p) => p.isAvailable && !p.isDeleted).length;
  const countHidden = properties.filter((p) => !p.isAvailable && !p.isDeleted).length;
  const countDeleted = properties.filter((p) => p.isDeleted).length;

  return (
    <div className="admin-properties-view">
      {/* Header section */}
      <div className="admin-view-header">
        <div>
          <h2 className="admin-view-title">Gestion des Annonces</h2>
          <p className="admin-view-subtitle">
            Consultez les biens et résidences et gérez les annonces immobilières.
          </p>
        </div>
      </div>

      {/* Feedback banner */}
      {feedback.message && (
        <div
          className={`auth-alert ${feedback.type === 'success' ? 'auth-alert-success' : 'auth-alert-error'}`}
          style={{ marginBottom: '20px' }}
        >
          {feedback.message}
        </div>
      )}

      {/* Toolbar: Filtres et recherche */}
      <div className="admin-table-toolbar">
        <div className="admin-filter-group">
          <button
            type="button"
            className={`admin-filter-pill ${filterStatus === 'ALL' ? 'active' : ''}`}
            onClick={() => setFilterStatus('ALL')}
          >
            Tous <span className="pill-count">{countTotal}</span>
          </button>
          <button
            type="button"
            className={`admin-filter-pill ${filterStatus === 'AVAILABLE' ? 'active' : ''}`}
            onClick={() => setFilterStatus('AVAILABLE')}
          >
            Disponibles <span className="pill-count">{countAvailable}</span>
          </button>
          <button
            type="button"
            className={`admin-filter-pill ${filterStatus === 'HIDDEN' ? 'active' : ''}`}
            onClick={() => setFilterStatus('HIDDEN')}
          >
            Masqués <span className="pill-count">{countHidden}</span>
          </button>
          {countDeleted > 0 && (
            <button
              type="button"
              className={`admin-filter-pill ${filterStatus === 'DELETED' ? 'active' : ''}`}
              onClick={() => setFilterStatus('DELETED')}
            >
              Supprimés <span className="pill-count">{countDeleted}</span>
            </button>
          )}
        </div>

        <div className="admin-search-wrapper">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#94a3b8" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <circle cx="11" cy="11" r="8" />
            <line x1="21" y1="21" x2="16.65" y2="16.65" />
          </svg>
          <input
            type="text"
            placeholder="Rechercher par titre, ville, propriétaire..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="admin-search-input"
          />
        </div>
      </div>

      {/* Table des biens */}
      <div className="admin-table-container">
        {loading ? (
          <div className="admin-table-loading">
            <div className="spinner-sm"></div>
            <span>Chargement des annonces...</span>
          </div>
        ) : filteredProperties.length === 0 ? (
          <div className="admin-table-empty">
            <p>Aucune annonce trouvée pour ce filtre.</p>
          </div>
        ) : (
          <table className="admin-table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th>Titre</th>
                <th>Propriétaire</th>
                <th>Ville</th>
                <th>Statut</th>
                <th>Motif de modération</th>
                <th style={{ textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredProperties.map((p) => {
                const ownerName =
                  `${p.owner?.firstName || ''} ${p.owner?.lastName || ''}`.trim() ||
                  p.owner?.email ||
                  '—';
                const isProcessing = actionLoading === `${p.listingType}-${p.id}`;

                return (
                  <tr key={`${p.listingType}-${p.id}`}>
                    <td className="user-cell-id">#{p.id}</td>
                    <td>
                      <div className="property-title-cell">
                        <span className="user-fullname">{p.title || 'Sans titre'}</span>
                        <span className="property-price-hint">{p.listingType === 'residence' ? 'Résidence' : 'Bien'}</span>
                        {p.price && (
                          <span className="property-price-hint">
                            {Number(p.price).toLocaleString('fr-FR')} MAD
                          </span>
                        )}
                      </div>
                    </td>
                    <td>{ownerName}</td>
                    <td>{p.city || '—'}</td>
                    <td>
                      {p.isDeleted ? (
                        <span className="badge badge-danger">Supprimé</span>
                      ) : p.isAvailable ? (
                        <span className="badge badge-success">Disponible</span>
                      ) : (
                        <span className="badge badge-warning">Masqué</span>
                      )}
                    </td>
                    <td style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere', maxWidth: 280 }}>{p.moderationReason || (!p.isAvailable || p.isDeleted ? 'Aucun motif enregistré' : '—')}</td>
                    <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                      {!p.permanentlyDeleted && <button type="button" className="btn-action btn-secondary" onClick={() => setSelected(p)}>Voir les détails</button>}
                      {/* Bouton Masquer / Afficher (orange) */}
                      {!p.isDeleted && (
                        <button
                          type="button"
                          className="btn-action btn-warning"
                          onClick={() => p.isAvailable ? setModeration({ listing: p, action: 'hide' }) : handleToggle(p)}
                          disabled={isProcessing}
                          title={p.isAvailable ? 'Masquer cette annonce' : 'Rendre cette annonce visible'}
                        >
                          {isProcessing ? '...' : p.isAvailable ? 'Masquer' : 'Afficher'}
                        </button>
                      )}

                      {/* Bouton Supprimer Définitivement (rouge) */}
                      {!p.permanentlyDeleted && <button
                        type="button"
                        className="btn-action btn-danger"
                        onClick={() => setModeration({ listing: p, action: 'delete' })}
                        disabled={isProcessing}
                        title="Supprimer définitivement cette annonce"
                      >
                        {isProcessing ? '...' : 'Supprimer Définitivement'}
                      </button>}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
      {moderation && <ModerationReasonModal title={moderation.action === 'hide' ? 'Masquer cette annonce' : 'Supprimer définitivement cette annonce'} description={moderation.action === 'delete' ? (moderation.listing.listingType === 'residence' ? 'Cette action est irréversible. Les biens associés seront conservés et détachés de la résidence.' : 'Cette action est irréversible.') : `Annonce : ${moderation.listing.title}`} onCancel={() => setModeration(null)} onConfirm={(reason) => { const { listing, action } = moderation; setModeration(null); handleModeration(listing, action, reason); }} />}
      {selected && (
        <div className="agency-modal-overlay" onClick={() => setSelected(null)}>
          <div className="agency-modal-card" role="dialog" aria-modal="true" aria-labelledby="listing-details-title" onClick={e => e.stopPropagation()} style={{ maxHeight: '90vh', overflowY: 'auto', width: 'min(680px, 95vw)' }}>
            <div className="agency-modal-header">
              <h2 id="listing-details-title" className="agency-modal-title">{selected.title || 'Annonce sans titre'}</h2>
              <button type="button" className="agency-modal-close" aria-label="Fermer" onClick={() => setSelected(null)}>×</button>
            </div>
            <div style={{ padding: '20px 28px' }}>
              <p><strong>Type :</strong> {selected.listingType === 'residence' ? 'Résidence' : 'Bien immobilier'}</p>
              <p><strong>Adresse :</strong> {[selected.address, selected.city].filter(Boolean).join(', ') || 'Non renseignée'}</p>
              <p><strong>Propriétaire :</strong> {`${selected.owner?.firstName || ''} ${selected.owner?.lastName || ''}`.trim() || selected.owner?.email || 'Non renseigné'}</p>
              {selected.price != null && <p><strong>Prix :</strong> {Number(selected.price).toLocaleString('fr-FR')} MAD</p>}
              {selected.surfaceArea != null && <p><strong>Surface :</strong> {selected.surfaceArea} m²</p>}
              {selected.type && <p><strong>Catégorie :</strong> {selected.type}</p>}
              <p><strong>Description :</strong> {selected.description || 'Non renseignée'}</p>
              <h3>Images</h3>
              {selected.images?.length ? <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>{selected.images.map((img, index) => <img key={img.id || index} src={getImageUrl(img.imageUrl)} alt={`${selected.title || 'Annonce'} — image ${index + 1}`} style={{ width: '100%', height: 140, objectFit: 'cover', borderRadius: 8 }} />)}</div> : <p>Aucune image disponible.</p>}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default AdminProperties;
