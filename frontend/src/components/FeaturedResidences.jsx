import DetailIcon from './property/DetailIcon';
import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { getAllResidences, getAllProperties, incrementResidenceViews } from '../services/api';
import ResidenceCard from './ResidenceCard';
import Pagination from './Pagination';
import ImageViewer from './ImageViewer';
import ReportModal from './property/ReportModal';
import PanoramaSection from './PanoramaSection';
import { useAuth } from '../context/AuthContext';
import { getImageUrl, DEFAULT_PLACEHOLDER_IMAGE } from '../utils/imageUtils';
import { MOROCCAN_CITIES } from './SearchBar';

const DEFAULT_RESIDENCES = [
  {
    id: 101,
    name: 'Résidences Al Manar',
    description: 'Ensemble résidentiel haut de gamme avec espaces verts paysagers, conciergerie et sécurité 24/7.',
    address: 'Boulevard Franklin Roosevelt, Anfa',
    city: 'Casablanca',
    agency: 'Résidences Al Manar',
    image: 'https://images.unsplash.com/photo-1545324418-cc1a3fa10c00?auto=format&fit=crop&w=900&q=80',
    propertiesCount: 8,
    badge: 'Programme Neuf',
  },
  {
    id: 102,
    name: "Les Jardins de l'Atlas",
    description: 'Domaine résidentiel prestigieux offrant villas d’architecte et appartements avec vue imprenable.',
    address: "Route de l'Ourika, Km 14",
    city: 'Marrakech',
    agency: 'Atlas Immobilier',
    image: 'https://images.unsplash.com/photo-1512917774080-9991f1c4c750?auto=format&fit=crop&w=900&q=80',
    propertiesCount: 5,
    badge: 'Luxe & Sérénité',
  },
  {
    id: 103,
    name: 'Marina Bay Waterfront',
    description: 'Complexe résidentiel contemporain en front de mer avec terrasses privatives et accès portuaire.',
    address: 'Baie de Tanger, Boulevard Maritime',
    city: 'Tanger',
    agency: 'Karim Benali',
    image: 'https://images.unsplash.com/photo-1574362848149-11496d93a7c7?auto=format&fit=crop&w=900&q=80',
    propertiesCount: 12,
    badge: 'Front de Mer',
  },
];

const FeaturedResidences = ({ onSelectResidence }) => {
  const { user, isAuthenticated } = useAuth();
  const [reportResidence, setReportResidence] = useState(null);
  const [residences, setResidences] = useState([]);
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedResidence, setSelectedResidence] = useState(null);
  const [page, setPage] = useState(1);
  const [search, setSearch] = useState('');
  const [city, setCity] = useState('');
  const [propertyType, setPropertyType] = useState('');
  const [purpose, setPurpose] = useState('');
  const [viewImage, setViewImage] = useState(null);
  const [selectedPhoto, setSelectedPhoto] = useState(null);

  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      try {
        const [resList, propList] = await Promise.all([
          getAllResidences().catch(() => []),
          getAllProperties().catch(() => []),
        ]);

        const validProps = Array.isArray(propList) ? propList.filter((p) => !p.isDeleted) : [];
        setProperties(validProps);

        if (Array.isArray(resList) && resList.length > 0) {
          const nonDeleted = resList.filter((r) => !r.isDeleted);
          if (nonDeleted.length > 0) {
            setResidences(nonDeleted);
          } else {
            setResidences(DEFAULT_RESIDENCES);
          }
        } else {
          setResidences(DEFAULT_RESIDENCES);
        }
      } catch (err) {
        setResidences(DEFAULT_RESIDENCES);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, []);

  // Incrémentation automatique des vues au chargement/ouverture des détails de la résidence
  useEffect(() => {
    if (selectedResidence?.id) {
      incrementResidenceViews(selectedResidence.id)
        .then((updated) => {
          if (updated && updated.views !== undefined) {
            setSelectedResidence((prev) => (prev ? { ...prev, views: updated.views } : prev));
            setResidences((prev) =>
              prev.map((r) => (r.id === selectedResidence.id ? { ...r, views: updated.views } : r))
            );
          }
        })
        .catch(() => {});
    }
  }, [selectedResidence?.id]);

  const getResidenceCount = (residenceId) => {
    return properties.filter((p) => p.residence?.id === residenceId).length;
  };

  const getAgencyName = (res) => {
    if (res.agency) return res.agency;
    if (res.owner) {
      const name = `${res.owner.firstName || ''} ${res.owner.lastName || ''}`.trim();
      return name || res.owner.email || 'Agence partenaire';
    }
    return 'Agence partenaire';
  };

  const getImage = (res) => {
    if (!res) return DEFAULT_PLACEHOLDER_IMAGE;
    let displayImage = null;
    if (res.images && res.images.length > 0) {
      // Cherche spécifiquement l'image qui a isPrimary = true
      const primaryImg = res.images.find((img) => img.isPrimary === true || img.primary === true);
      // Si elle n'existe pas (bug), prend la première par défaut
      displayImage = primaryImg ? primaryImg : res.images[0];
    }
    if (displayImage) {
      const path = typeof displayImage === 'string' ? displayImage : displayImage.imageUrl;
      return getImageUrl(path);
    }
    if (res.image) return getImageUrl(res.image);
    return DEFAULT_PLACEHOLDER_IMAGE;
  };

  const sortedResidences = [...residences].sort((a, b) => (Number(b.views) || 0) - (Number(a.views) || 0));
  const trendingIds = new Set(sortedResidences.slice(0, 3).map((res) => res.id));
  const normalizeCity = (value) => (value || '').trim().normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('fr');
  const cityMap = new Map(MOROCCAN_CITIES.map((name) => [normalizeCity(name), name]));
  residences.forEach((res) => {
    const name = res.city?.trim();
    if (name && !cityMap.has(normalizeCity(name))) cityMap.set(normalizeCity(name), name);
  });
  const cities = [...cityMap.values()].sort((a, b) => a.localeCompare(b, 'fr'));
  const filteredResidences = sortedResidences.filter((res) => {
    const query = search.trim().toLocaleLowerCase('fr');
    if (query && ![res.name, res.address, res.city].some((value) => value?.toLocaleLowerCase('fr').includes(query))) return false;
    if (city && normalizeCity(res.city) !== normalizeCity(city)) return false;
    if (propertyType || purpose) {
      return properties.some((property) => Number(property.residence?.id) === Number(res.id)
        && (!propertyType || property.type === propertyType)
        && (!purpose || property.purpose === purpose));
    }
    return true;
  });
  const resetFilters = () => {
    setSearch(''); setCity(''); setPropertyType(''); setPurpose(''); setPage(1);
  };

  const residencePhotos = (selectedResidence?.images || []).map(photo => typeof photo === 'string' ? photo : photo?.imageUrl).filter(Boolean).map(getImageUrl);
  const currentPhoto = selectedResidence ? selectedPhoto || getImage(selectedResidence) : null;
  const currentPhotoIndex = Math.max(0, residencePhotos.indexOf(currentPhoto));

  return (
    <section id="residences" className="urbanet-section urbanet-residences-section">
      <div className="urbanet-container">
        {/* Section Header */}
        <div className="urbanet-section-header">
          <div className="urbanet-section-title-group">
            <span className="urbanet-section-label">PROGRAMMES NEUFS & RÉSIDENCES</span>
            <h2 className="urbanet-section-heading">Explorez les résidences de nos agences</h2>
            <p className="urbanet-section-subheading">
              Ensembles immobiliers d’exception et programmes neufs développés par nos agences partenaires.
            </p>
          </div>
          <a href="#annonces" className="urbanet-btn-view-all">
            Voir tous les biens
            <svg
              width="16"
              height="16"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2.2"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <line x1="5" y1="12" x2="19" y2="12" />
              <polyline points="12 5 19 12 12 19" />
            </svg>
          </a>
        </div>

        <div className="residence-filters" aria-label="Filtres des résidences">
          <label>Recherche
            <input type="search" placeholder="Nom, adresse ou ville" value={search} onChange={(event) => { setSearch(event.target.value); setPage(1); }} />
          </label>
          <label>Ville
            <select value={city} onChange={(event) => { setCity(event.target.value); setPage(1); }}>
              <option value="">Toutes les villes</option>
              {cities.map((name) => <option key={name} value={name}>{name}</option>)}
            </select>
          </label>
          <label>Type de bien associé
            <select value={propertyType} onChange={(event) => { setPropertyType(event.target.value); setPage(1); }}>
              <option value="">Tous les types</option>
              <option value="APARTMENT">Appartement</option>
              <option value="OFFICE">Bureau</option>
              <option value="COMMERCIAL">Local commercial</option>
            </select>
          </label>
          <label>Transaction du bien associé
            <select value={purpose} onChange={(event) => { setPurpose(event.target.value); setPage(1); }}>
              <option value="">Toutes</option><option value="SALE">À vendre</option><option value="RENT">À louer</option>
            </select>
          </label>
          <button type="button" className="urbanet-btn-view-all" onClick={resetFilters}>Effacer les filtres</button>
        </div>
        {!loading && <p className="residence-filter-count" role="status">{filteredResidences.length} résidence{filteredResidences.length > 1 ? 's' : ''} trouvée{filteredResidences.length > 1 ? 's' : ''}</p>}

        {/* Loading skeleton */}
        {loading && (
          <div className="urbanet-properties-grid">
            {[1, 2, 3].map((n) => (
              <div key={n} className="urbanet-property-card property-skeleton-card">
                <div className="skeleton-img"></div>
                <div className="skeleton-body">
                  <div className="skeleton-line" style={{ width: '40%' }}></div>
                  <div className="skeleton-line" style={{ width: '80%' }}></div>
                  <div className="skeleton-line" style={{ width: '60%' }}></div>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Residences Grid */}
        {!loading && (
          <div className="urbanet-properties-grid urbanet-residences-grid">
            {filteredResidences.slice((page - 1) * 9, page * 9).map((res) => (
              <ResidenceCard
                key={res.id}
                residence={res}
                trending={trendingIds.has(res.id)}
                propertiesCount={getResidenceCount(res.id)}
                onSelect={(selected) => { setSelectedPhoto(null); setSelectedResidence(selected); }}
              />
            ))}
          </div>
        )}

        {!loading && filteredResidences.length === 0 && <p>Aucune résidence ne correspond à ces critères.</p>}
        {!loading && <Pagination page={page} count={Math.ceil(filteredResidences.length / 9)} onChange={setPage} />}

        {/* Modal Détails Résidence */}
        {selectedResidence && (
          <div className="residence-modal-overlay">
            <div className="residence-modal-card" onClick={(e) => e.stopPropagation()}>
              <div className="residence-modal-header">
                <div>
                  <span className="residence-modal-badge">Résidence & Programme Neuf</span>
                  <h2 className="residence-modal-title">{selectedResidence.name}</h2>
                  <p className="residence-modal-location">
                    <DetailIcon name="pin" size={18} /> {selectedResidence.address ? `${selectedResidence.address}, ` : ''}{selectedResidence.city || 'Maroc'}
                  </p>
                </div>
                <button
                  type="button"
                  className="residence-modal-close"
                  onClick={() => setSelectedResidence(null)}
                  aria-label="Fermer"
                >
                  ✕
                </button>
              </div>

              <div className="residence-modal-body">
                <div className="residence-modal-gallery"><button type="button" className="image-open-button" aria-label="Voir la photo en entier"
                  onClick={() => setViewImage(selectedPhoto || getImage(selectedResidence))}>
                <img
                  src={selectedPhoto || getImage(selectedResidence)}
                  alt={selectedResidence.name}
                  className="residence-modal-img"
                  onError={(e) => {
                    e.currentTarget.onerror = null;
                    e.currentTarget.src = DEFAULT_PLACEHOLDER_IMAGE;
                  }}
                />
                </button>
                {residencePhotos.length > 1 && <>
                  <button type="button" className="details-gallery-arrow details-gallery-prev" aria-label="Photo précédente" onClick={() => setSelectedPhoto(residencePhotos[(currentPhotoIndex - 1 + residencePhotos.length) % residencePhotos.length])}>‹</button>
                  <button type="button" className="details-gallery-arrow details-gallery-next" aria-label="Photo suivante" onClick={() => setSelectedPhoto(residencePhotos[(currentPhotoIndex + 1) % residencePhotos.length])}>›</button>
                </>}</div>
                {selectedResidence.images?.length > 1 && (
                  <div className="residence-photo-thumbnails">
                    {selectedResidence.images.map((photo, index) => {
                      const src = getImageUrl(typeof photo === 'string' ? photo : photo.imageUrl);
                      return <button type="button" key={index} onClick={() => setSelectedPhoto(src)}
                        aria-label={`Afficher la photo ${index + 1}`} aria-pressed={(selectedPhoto || getImage(selectedResidence)) === src}>
                        <img src={src} alt="" />
                      </button>;
                    })}
                  </div>
                )}

                <div className="residence-modal-info">
                  <PanoramaSection key={selectedResidence.id} urls={[selectedResidence.panoramaUrl, selectedResidence.panoramaUrl2, selectedResidence.panoramaUrl3]} title={selectedResidence.name} />
                  <h4 className="residence-modal-subtitle">Description du programme</h4>
                  <p className="residence-modal-desc">
                    {selectedResidence.description || 'Ensemble résidentiel haut de gamme développé avec soin par l’agence partenaire.'}
                  </p>

                  <div className="residence-modal-details-grid">
                    <div className="residence-detail-item">
                      <span className="detail-item-label">Ville</span>
                      <span className="detail-item-val">{selectedResidence.city || 'Maroc'}</span>
                    </div>
                    <div className="residence-detail-item">
                      <span className="detail-item-label">Adresse</span>
                      <span className="detail-item-val">{selectedResidence.address || 'Non spécifiée'}</span>
                    </div>
                    <div className="residence-detail-item">
                      <span className="detail-item-label">Agence responsable</span>
                      <span className="detail-item-val">{getAgencyName(selectedResidence)}</span>
                    </div>
                    <div className="residence-detail-item">
                      <span className="detail-item-label">Biens disponibles</span>
                      <span className="detail-item-val">
                        {getResidenceCount(selectedResidence.id)} bien(s)
                      </span>
                    </div>
                    <div className="residence-detail-item">
                      <span className="detail-item-label">Consultations</span>
                      <span className="detail-item-val residence-views-value">
                        <DetailIcon name="eye" size={18} /> <span>{selectedResidence.views != null ? selectedResidence.views : 0} vues</span>
                      </span>
                    </div>
                  </div>

                  <div className="residence-modal-actions residence-profile-actions">
                    {selectedResidence.owner?.id && <Link className="agency-btn-cancel public-profile-link" to={`/vendeurs/${selectedResidence.owner.id}`}>{user?.id === selectedResidence.owner.id ? 'Voir mon profil' : selectedResidence.owner.role === 'PROFESSIONAL' ? 'Voir le profil de l’agence' : 'Voir le profil du propriétaire'}</Link>}
                    {isAuthenticated && user?.role === 'CLIENT' && selectedResidence.owner?.id && user.id !== selectedResidence.owner.id && (
                      <button type="button" className="agency-btn-cancel" onClick={() => setReportResidence(selectedResidence)}>Signaler cette annonce</button>
                    )}
                    <a
                      href="#annonces"
                      onClick={() => {
                        setSelectedResidence(null);
                        if (onSelectResidence) onSelectResidence(selectedResidence.id);
                      }}
                      className="btn-urbanet-primary"
                      style={{ textAlign: 'center', textDecoration: 'none' }}
                    >
                      Voir les biens associés à cette résidence
                    </a>
                  </div>
                </div>
              </div>
            </div>
          </div>
        )}
        {reportResidence && <ReportModal property={reportResidence} user={user} isResidence onClose={() => setReportResidence(null)} />}
        {viewImage && <ImageViewer src={viewImage} images={residencePhotos} initialIndex={currentPhotoIndex} alt={selectedResidence?.name || 'Résidence'} onClose={() => setViewImage(null)} />}
      </div>
    </section>
  );
};

export default FeaturedResidences;
