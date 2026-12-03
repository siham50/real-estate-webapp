import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import Header from '../components/Header';
import Footer from '../components/Footer';
import ClientReviewsList from '../components/client/ClientReviewsList';
import EditProfileForm from '../components/profile/EditProfileForm';
import { useAuth } from '../context/AuthContext';
import { uploadFile, updateIdentityDocuments } from '../services/api';

const ClientProfilePage = () => {
  const { user, updateUserState, logout } = useAuth();

  const [cinFiles, setCinFiles] = useState([]);
  const [removedDocuments, setRemovedDocuments] = useState([]);
  const [cinDragOver, setCinDragOver] = useState(false);

  const [uploadingCin, setUploadingCin] = useState(false);
  const [message, setMessage] = useState({ type: '', text: '' });

  const existingDocuments = [user?.identityDocumentUrl, user?.identityDocumentUrl2]
    .filter(url => url && !removedDocuments.includes(url));

  const handleCinFileChange = (files) => {
    const selected = Array.from(files || []);
    if (!selected.length) return;

    const validTypes = ['image/jpeg', 'image/png', 'image/webp', 'application/pdf'];
    if (selected.some(file => !validTypes.includes(file.type))) {
      setMessage({
        type: 'error',
        text: 'Format non supporté. Veuillez choisir une image (JPG, PNG, WEBP) ou un PDF.',
      });
      return;
    }

    if (selected.some(file => file.size > 10 * 1024 * 1024)) {
      setMessage({
        type: 'error',
        text: 'Chaque fichier doit peser au maximum 10 Mo.',
      });
      return;
    }

    if (selected.length + cinFiles.length + existingDocuments.length > 2) {
      setMessage({ type: 'error', text: 'Vous pouvez transmettre au maximum deux documents.' });
      return;
    }
    setCinFiles(previous => [...previous, ...selected]);
    setMessage({ type: '', text: '' });
  };

  const handleVerifyCin = async (e) => {
    e.preventDefault();
    if (!cinFiles.length && !removedDocuments.length) {
      setMessage({
        type: 'error',
        text: 'Veuillez sélectionner un fichier (image ou document) de CIN avant de transmettre.',
      });
      return;
    }
    if (!cinFiles.length && !existingDocuments.length) {
      setMessage({ type: 'error', text: 'Conservez ou ajoutez au moins un document.' });
      return;
    }

    setUploadingCin(true);
    setMessage({ type: '', text: '' });

    try {
      const urls = [...existingDocuments];
      for (const file of cinFiles) {
        urls.push(await uploadFile(file));
      }
      const updated = await updateIdentityDocuments(user.id, urls);
      updateUserState(updated);
      setCinFiles([]);
      setRemovedDocuments([]);
      setMessage({
        type: 'success',
        text: "Documents CIN transmis avec succès. En attente de validation par l'administrateur.",
      });
    } catch (err) {
      setMessage({
        type: 'error',
        text: err.response?.data?.message || err.message || "Erreur lors de l'envoi de la CIN.",
      });
    } finally {
      setUploadingCin(false);
    }
  };

  return (
    <div className="urbanet-app-root">
      <Header />
      <main className="profile-page-main">
        <div className="urbanet-container">
          {/* Welcome Banner */}
          <div className="profile-header-banner">
            <div>
              <span className="profile-role-tag">Espace Particulier</span>
              <h1 className="profile-heading">
                Bonjour, {user?.firstName} {user?.lastName}
              </h1>
              <p className="profile-subheading">{user?.email}</p>
            </div>
            <button type="button" onClick={logout} className="btn-profile-logout">
              Se déconnecter
            </button>
          </div>

          {/* Feedback alerts */}
          {message.text && (
            <div className={`auth-alert ${message.type === 'success' ? 'auth-alert-success' : 'auth-alert-error'}`}>
              {message.text}
            </div>
          )}

          {/* Grid Layout: Status & Profile Details */}
          <div className="profile-grid">
            {/* Left: Mon Profil */}
            <div className="profile-card">
              <div className="profile-card-header">
                <div className="card-icon-badge">
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                    <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                    <circle cx="12" cy="7" r="4" />
                  </svg>
                </div>
                <div>
                  <h2 className="card-section-title">Mon Profil</h2>
                  <p className="card-section-desc">Gérez vos informations personnelles</p>
                </div>
              </div>

              <EditProfileForm onProfileUpdated={(updated) => updateUserState(updated)} />
            </div>

            {/* Right: Vérification d'identité et favoris */}
            <div className="profile-side-column">
            <div className="profile-card">
              <div className="profile-card-header">
                <div className="card-icon-badge">
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                    <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
                    <polyline points="9 12 11 14 15 10" />
                  </svg>
                </div>
                <div>
                  <h2 className="card-section-title">Vérification d'identité</h2>
                  <p className="card-section-desc">Validation légale de votre Carte d'Identité Nationale</p>
                </div>
              </div>

              <div className="verification-status-box">
                <div className="status-indicator-row">
                  <span className="status-label-text">Vérification de la CIN :</span>
                  {user?.isIdentityVerified === true ? (
                    <span className="badge-status badge-verified">
                      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
                        <polyline points="20 6 9 17 4 12" />
                      </svg>
                      Identité vérifiée
                    </span>
                  ) : user?.identityDocumentUrl ? (
                    <span className="badge-status badge-pending">
                      En attente de validation par l'administrateur
                    </span>
                  ) : (
                    <span className="badge-status badge-unverified">
                      Non vérifié
                    </span>
                  )}
                </div>

                <p className="status-help-text">
                  La vérification de votre identité est obligatoire pour publier des annonces ou réserver des visites prioritaires en toute sécurité.
                </p>

                {existingDocuments.length > 0 && (
                  <div className="current-cin-box">
                    <span className="current-cin-title">Documents transmis ({existingDocuments.length}/2)</span>
                    {existingDocuments.map((url, index) => (
                      <div className="current-cin-preview-wrapper" key={url}>
                        <span className="current-cin-pdf-badge">Document {index + 1} enregistré</span>
                        {user?.isIdentityVerified !== true && (
                          <button type="button" onClick={() => setRemovedDocuments(previous => [...previous, url])}>Retirer</button>
                        )}
                      </div>
                    ))}
                    <span className="current-cin-note">
                      {user?.isIdentityVerified ? 'Vos documents ont été validés par un administrateur.' : "En attente de validation par l'administrateur."}
                    </span>
                  </div>
                )}

                {user?.isIdentityVerified !== true && (
                  <form onSubmit={handleVerifyCin} className="cin-upload-form">
                    <div className="form-group">
                      <label htmlFor="cin-file-input">Documents CIN (2 maximum)</label>
                      <div className={'cin-dropzone ' + (cinDragOver ? 'cin-dropzone-active' : '')}
                        onDragOver={event => { event.preventDefault(); setCinDragOver(true); }}
                        onDragLeave={() => setCinDragOver(false)}
                        onDrop={event => {
                          event.preventDefault();
                          setCinDragOver(false);
                          handleCinFileChange(event.dataTransfer.files);
                        }}>
                        <div className="cin-dropzone-placeholder">
                          <div className="cin-upload-icon" aria-hidden="true">⬆</div>
                          <p className="cin-dropzone-title">Glissez vos documents ici</p>
                          <label htmlFor="cin-file-input" className="cin-browse-link">Parcourir les fichiers</label>
                          <p className="cin-dropzone-formats">JPG, PNG, WEBP ou PDF — 10 Mo maximum par fichier</p>
                          <input id="cin-file-input" type="file" multiple
                            accept="image/jpeg,image/png,image/webp,application/pdf"
                            style={{ position: 'absolute', width: '1px', height: '1px', overflow: 'hidden', clipPath: 'inset(50%)' }}
                            onChange={event => { handleCinFileChange(event.target.files); event.target.value = ''; }} />
                        </div>
                      </div>
                    </div>
                    {cinFiles.length > 0 && <ul>
                      {cinFiles.map((file, index) => <li key={index}>
                        {file.name} <button type="button" aria-label={'Retirer ' + file.name}
                          onClick={() => setCinFiles(previous => previous.filter((_, i) => i !== index))}>Retirer</button>
                      </li>)}
                    </ul>}
                    <button type="submit" disabled={uploadingCin || (!cinFiles.length && !removedDocuments.length)}
                      className="btn-urbanet-secondary">
                      {uploadingCin ? 'Envoi en cours...' : 'Envoyer mes documents'}
                    </button>
                  </form>
                )}
              </div>
            </div>
            </div>
          </div>

          {/* Quick Actions / Navigation Cards */}
          <div className="profile-actions-grid">
            <div className="action-card">
              <div className="action-card-icon">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
                  <polyline points="9 22 9 12 15 12 15 22" />
                </svg>
              </div>
              <div className="action-card-content">
                <h3 className="action-card-title">Mes Annonces</h3>
                <p className="action-card-desc">
                  Consultez, publiez et gérez vos biens immobiliers mis en vente ou en location.
                </p>
                <Link to="/client/dashboard" className="action-card-link">
                  Gérer mes biens →
                </Link>
              </div>
            </div>

          </div>

          {/* Section Mes avis et notes sur d'autres annonces */}
          <section className="client-reviews-section" style={{ marginTop: '30px' }}>
            <ClientReviewsList clientId={user?.id} />
          </section>
        </div>
      </main>
      <Footer />
    </div>
  );
};

export default ClientProfilePage;
