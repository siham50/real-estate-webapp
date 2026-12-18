import DetailIcon from '../components/property/DetailIcon';
import React, { useEffect, useState } from 'react';
import PasswordInput from '../components/PasswordInput';
import GoogleAccountButton from '../components/GoogleAccountButton';
import ProfilePhotoCropper from '../components/profile/ProfilePhotoCropper';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { uploadFile, uploadProfileImage, startGoogleRegistration, verifyGoogleCode, completeLocalRegistration } from '../services/api';

const RegisterPage = () => {
  const navigate = useNavigate();
  const { register, registerWithGoogle } = useAuth();
  const [challenge, setChallenge] = useState(null);
  const [code, setCode] = useState('');
  const [ticket, setTicket] = useState('');

  const [formData, setFormData] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    phone: '',
    role: 'CLIENT', // "CLIENT" ou "PROFESSIONAL"
    companyName: '',
    rcNumber: '',
    iceNumber: '',
    bio: '',
  });

  const [legalDocs, setLegalDocs] = useState([]);
  const [profilePhoto, setProfilePhoto] = useState(null);
  const [cropSource, setCropSource] = useState(null);
  const [photoPreview, setPhotoPreview] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [statusText, setStatusText] = useState('');

  useEffect(() => {
    if (!profilePhoto) { setPhotoPreview(''); return undefined; }
    const url = URL.createObjectURL(profilePhoto); setPhotoPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [profilePhoto]);

  const saveProfilePhotos = async token => {
    const attempts = [];
    if (profilePhoto && !token) return false;
    if (profilePhoto) attempts.push(uploadProfileImage('profile', profilePhoto, token));
    const results = await Promise.allSettled(attempts);
    return results.every(result => result.status === 'fulfilled');
  };

  const sendCode = async (credential, profile) => {
    if (loading) return;
    setLoading(true);
    setError('');
    setStatusText('Envoi du code…');
    try {
      const response = profile ? await register(profile) : await startGoogleRegistration(credential);
      setChallenge({ ...response, credential, profile });
      setCode('');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
      setStatusText('');
    }
  };

  const confirmCode = async (event) => {
    event.preventDefault();
    setLoading(true);
    setError('');
    try {
      const response = await verifyGoogleCode(challenge.challengeId, code);
      if (challenge.profile) {
        const account = await completeLocalRegistration(response.ticket, challenge.profile);
        const saved = await saveProfilePhotos(account?.token);
        navigate('/login', { replace: true, state: { successMessage: saved ? 'Adresse vérifiée et compte créé. Vous pouvez vous connecter.' : 'Compte créé. Certaines images n’ont pas été enregistrées ; ajoutez-les depuis votre profil après connexion.' } });
        return;
      }
      setTicket(response.ticket);
      setChallenge({ email: challenge.email });
      setCode('');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const resetGoogle = () => {
    setChallenge(null);
    setTicket('');
    setCode('');
    setError('');
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  const handleLegalDocsChange = (e) => {
    const selected = Array.from(e.target.files || []);
    if (selected.length === 0) return;

    setLegalDocs((prev) => {
      // Éviter les doublons par nom et taille
      const existingKey = new Set(prev.map((f) => `${f.name}-${f.size}`));
      const newFiles = selected.filter((f) => !existingKey.has(`${f.name}-${f.size}`));

      const combined = [...prev, ...newFiles];
      if (combined.length > 5) {
        setError("Vous pouvez ajouter jusqu'à 5 documents justificatifs maximum. Les 5 premiers ont été retenus.");
        return combined.slice(0, 5);
      }
      setError('');
      return combined;
    });

    // Réinitialiser la valeur de l'input pour permettre des ajouts successifs
    e.target.value = '';
  };

  const handleRemoveLegalDoc = (index) => {
    setLegalDocs((prev) => prev.filter((_, i) => i !== index));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const submittedFields = new FormData(e.currentTarget);
    setError('');
    setLoading(true);

    try {
      if (profilePhoto && (!['image/jpeg', 'image/png'].includes(profilePhoto.type) || profilePhoto.size > 5 * 1024 * 1024)) throw new Error('La photo de profil doit être au format JPEG ou PNG et ne pas dépasser 5 Mo.');
      let documentUrls = [];
      if (formData.role === 'PROFESSIONAL' && legalDocs.length > 0) {
        for (let i = 0; i < legalDocs.length; i++) {
          setStatusText(`Upload des documents (${i + 1}/${legalDocs.length})...`);
          const url = await uploadFile(legalDocs[i]);
          documentUrls.push(url);
        }
      }

      setStatusText("Inscription en cours...");

      // Préparation du payload avec rôle exact attendu par le backend
      const payload = {
        firstName: formData.firstName.trim(),
        lastName: formData.lastName.trim(),
        ...(!ticket && { email: String(submittedFields.get('email') || '').trim(), password: String(submittedFields.get('password') || '') }),
        phone: formData.phone.trim(),
        bio: formData.bio.trim(),
        role: formData.role, // "CLIENT" ou "PROFESSIONAL"
        companyName: formData.role === 'PROFESSIONAL' ? formData.companyName.trim() : null,
        rcNumber: formData.role === 'PROFESSIONAL' ? formData.rcNumber.trim() : null,
        iceNumber: formData.role === 'PROFESSIONAL' ? formData.iceNumber.trim() : null,
        documentUrl: documentUrls.length > 0 ? documentUrls.join(',') : null,
        documentUrls: documentUrls.length > 0 ? documentUrls : null,
      };

      if (ticket) {
        const account = await registerWithGoogle(ticket, payload);
        const saved = await saveProfilePhotos(account?.token);
        navigate(account.role === 'PROFESSIONAL' ? '/agency/dashboard' : '/', { replace: true, state: saved ? null : { profileImageNotice: 'Compte créé. Certaines images n’ont pas été enregistrées ; ajoutez-les depuis votre profil.' } });
        return;
      }
      const pending = await register(payload);
      setChallenge({ ...pending, profile: payload });
      setCode('');
    } catch (err) {
      setError(err.message || "Une erreur est survenue lors de l'inscription.");
    } finally {
      setLoading(false);
      setStatusText('');
    }
  };

  return (
    <div className="auth-container">
      <div className="auth-card">
        <Link to="/" className="back-link">
          ← Retour à l'accueil
        </Link>

        {/* En-tête avec logo Urbanet */}
        <div className="auth-header">
          <Link to="/" className="urbanet-logo auth-logo-center">
            <div className="urbanet-logo-badge">
              <svg
                width="18"
                height="18"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2.2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
                <polyline points="9 22 9 12 15 12 15 22" />
              </svg>
            </div>
            <span className="urbanet-logo-title">Urbanet</span>
          </Link>
          <h1 className="auth-title">Créer un compte</h1>
          <p className="auth-subtitle">Rejoignez la plateforme immobilière Urbanet</p>
        </div>

        {/* Bandeau d'erreur rouge */}
        {error && <div className="auth-alert auth-alert-error">{error}</div>}

        {!challenge && <GoogleAccountButton signup onCredential={sendCode} />}
        {statusText && !challenge && <p role="status">{statusText}</p>}
        {challenge && !ticket ? (
          <form onSubmit={confirmCode} className="auth-form">
            <p role="status">Un code à six chiffres a été envoyé à <strong>{challenge.email}</strong>. Il est valable 10 minutes.</p>
            <div className="form-group">
              <label htmlFor="google-code">Code de vérification</label>
              <input id="google-code" className="auth-input" type="text" autoFocus autoComplete="one-time-code"
                inputMode="numeric" required pattern="[0-9]{6}" maxLength={6} value={code}
                onChange={(event) => setCode(event.target.value.replace(/\D/g, ''))} />
            </div>
            <button className="auth-btn" disabled={loading}>Vérifier le code</button>
            <button type="button" className="link-highlight" disabled={loading}
              onClick={() => sendCode(challenge.credential, challenge.profile)}>Renvoyer le code</button>
            <button type="button" className="back-link" disabled={loading} onClick={resetGoogle}>{challenge.profile ? 'Modifier le formulaire' : 'Changer de compte'}</button>
          </form>
        ) : (
        <form onSubmit={handleSubmit} className="auth-form">
          <section className="signup-public-profile" aria-labelledby="signup-public-profile-title">
            <div className="signup-public-profile-heading"><h2 id="signup-public-profile-title">Votre profil public</h2><p>Ajoutez une photo et une description pour vous présenter. Ces éléments sont facultatifs.</p></div>
            <div className="signup-public-profile-photo">
              {photoPreview ? <img className="signup-photo-preview" src={photoPreview} alt="Aperçu de votre photo de profil" /> : <div className="signup-photo-preview signup-photo-placeholder" aria-hidden="true"><svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6"><circle cx="12" cy="8" r="4"/><path d="M5 21v-2a7 7 0 0 1 14 0v2"/></svg></div>}
              <label className="profile-photo-upload" htmlFor="signup-photo">Choisir une photo<input id="signup-photo" type="file" accept="image/jpeg,image/png" onChange={e => { const file = e.target.files?.[0]; e.target.value = ''; if (!file) return; if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) { setError('Choisissez une image JPEG ou PNG de 5 Mo maximum.'); return; } setError(''); setCropSource(file); }} /></label>
              <span className="signup-photo-hint">JPEG ou PNG, 5 Mo maximum</span>
              {photoPreview && <button type="button" className="signup-remove-photo" onClick={() => setProfilePhoto(null)}>Retirer</button>}
            </div>
            <div className="signup-bio-field"><label htmlFor="signup-bio">Description du compte <span>(facultative)</span></label><textarea id="signup-bio" name="bio" className="auth-input" rows="4" maxLength={1000} value={formData.bio} onChange={handleChange} placeholder="Présentez-vous en quelques mots…" /><small>{formData.bio.length} / 1 000 caractères</small></div>
          </section>
          {cropSource && <ProfilePhotoCropper file={cropSource} onCancel={() => setCropSource(null)} onConfirm={file => { setProfilePhoto(file); setCropSource(null); }}/>}
          {ticket && (
            <div className="auth-alert auth-alert-success">
              Adresse vérifiée · {challenge.email}
              <button type="button" className="back-link" disabled={loading} onClick={resetGoogle}>Changer de compte</button>
            </div>
          )}
          <div className="form-row-2">
            <div className="form-group">
              <label htmlFor="firstName">Prénom</label>
              <input
                id="firstName"
                name="firstName"
                type="text"
                required
                className="auth-input"
                placeholder="Ex : Karim"
                value={formData.firstName}
                onChange={handleChange}
              />
            </div>
            <div className="form-group">
              <label htmlFor="lastName">Nom</label>
              <input
                id="lastName"
                name="lastName"
                type="text"
                required
                className="auth-input"
                placeholder="Ex : Benali"
                value={formData.lastName}
                onChange={handleChange}
              />
            </div>
          </div>

          {!ticket && <>
          <div className="form-group">
            <label htmlFor="email">Email</label>
            <input
              id="email"
              name="email"
              type="email"
              autoComplete="username"
              required
              className="auth-input"
              placeholder="votre.email@exemple.com"
              value={formData.email}
              onChange={handleChange}
            />
          </div>

          <div className="form-group">
            <label htmlFor="password">Mot de passe</label>
            <PasswordInput
              id="password"
              name="password"
              type="password"
              autoComplete="new-password"
              required
              className="auth-input"
              placeholder="••••••••"
              value={formData.password}
              onChange={handleChange}
            />
          </div>

          </>}
          <div className="form-group">
            <label htmlFor="phone">Téléphone</label>
            <input
              id="phone"
              name="phone"
              type="tel"
              required
              className="auth-input"
              placeholder="+212 6 XX XX XX XX"
              value={formData.phone}
              onChange={handleChange}
            />
          </div>

          {/* Sélecteur de rôle strict : CLIENT ou PROFESSIONAL */}
          <div className="form-group">
            <label htmlFor="role">Type de compte</label>
            <select
              id="role"
              name="role"
              className="auth-input auth-select"
              value={formData.role}
              onChange={handleChange}
            >
              <option value="CLIENT">Client</option>
              <option value="PROFESSIONAL">Professionnel (Agence)</option>
            </select>
          </div>

          {/* Champs dynamiques affichés si rôle = PROFESSIONAL */}
          {formData.role === 'PROFESSIONAL' && (
            <div className="role-specific-block">
              <div className="form-group">
                <label htmlFor="companyName">Nom de l'entreprise</label>
                <input
                  id="companyName"
                  name="companyName"
                  type="text"
                  required
                  className="auth-input"
                  placeholder="Ex : Atlas Immobilier SARL"
                  value={formData.companyName}
                  onChange={handleChange}
                />
              </div>

              <div className="form-row-2">
                <div className="form-group">
                  <label htmlFor="rcNumber">Numéro RC</label>
                  <input
                    id="rcNumber"
                    name="rcNumber"
                    type="text"
                    required
                    className="auth-input"
                    placeholder="Ex : RC 12345"
                    value={formData.rcNumber}
                    onChange={handleChange}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="iceNumber">Numéro ICE</label>
                  <input
                    id="iceNumber"
                    name="iceNumber"
                    type="text"
                    required
                    className="auth-input"
                    placeholder="Ex : 001234567890001"
                    value={formData.iceNumber}
                    onChange={handleChange}
                  />
                </div>
              </div>

              <div className="form-group">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                  <label htmlFor="legalDocsInput" style={{ margin: 0, fontWeight: 600 }}>
                    Documents légaux (RC / ICE / Justificatifs)
                  </label>
                  <span
                    style={{
                      fontSize: '0.8rem',
                      fontWeight: 600,
                      padding: '2px 8px',
                      borderRadius: '12px',
                      background: legalDocs.length === 5 ? '#fef3c7' : '#f1f5f9',
                      color: legalDocs.length === 5 ? '#b45309' : '#475569',
                    }}
                  >
                    {legalDocs.length} / 5 max
                  </span>
                </div>

                {/* Bouton d'ajout personnalisé pour éviter l'écrasement standard du navigateur */}
                {legalDocs.length < 5 ? (
                  <label
                    htmlFor="legalDocsInput"
                    style={{
                      display: 'flex',
                      flexDirection: 'column',
                      alignItems: 'center',
                      justifyContent: 'center',
                      gap: '6px',
                      padding: '16px',
                      border: '2px dashed #93c5fd',
                      borderRadius: '10px',
                      background: '#f8fafc',
                      cursor: 'pointer',
                      transition: 'all 0.2s ease',
                      textAlign: 'center',
                    }}
                    onMouseEnter={(e) => {
                      e.currentTarget.style.borderColor = '#2563eb';
                      e.currentTarget.style.background = '#eff6ff';
                    }}
                    onMouseLeave={(e) => {
                      e.currentTarget.style.borderColor = '#93c5fd';
                      e.currentTarget.style.background = '#f8fafc';
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: '#2563eb', fontWeight: 600, fontSize: '0.9rem' }}>
                      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
                        <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
                        <polyline points="17 8 12 3 7 8" />
                        <line x1="12" y1="3" x2="12" y2="15" />
                      </svg>
                      <span>
                        {legalDocs.length === 0
                          ? 'Choisir des fichiers (jusqu’à 5)'
                          : `+ Ajouter un autre fichier (${5 - legalDocs.length} restant${5 - legalDocs.length > 1 ? 's' : ''})`}
                      </span>
                    </div>
                    <span style={{ fontSize: '0.78rem', color: '#64748b' }}>
                      Cliquez pour sélectionner un ou plusieurs fichiers (PDF, JPG, PNG — max. 10 Mo)
                    </span>
                  </label>
                ) : (
                  <div
                    style={{
                      padding: '10px 14px',
                      background: '#ecfdf5',
                      border: '1px solid #a7f3d0',
                      borderRadius: '8px',
                      color: '#065f46',
                      fontSize: '0.85rem',
                      fontWeight: 500,
                      display: 'flex',
                      alignItems: 'center',
                      gap: '8px',
                    }}
                  >
                    <span>✓ Limite maximale de 5 documents atteinte.</span>
                  </div>
                )}

                <input
                  id="legalDocsInput"
                  name="legalDocs"
                  type="file"
                  multiple
                  accept="image/jpeg,image/png,image/webp,application/pdf"
                  style={{ display: 'none' }}
                  onChange={handleLegalDocsChange}
                />

                {legalDocs.length > 0 && (
                  <div style={{ marginTop: '12px', background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '10px', overflow: 'hidden' }}>
                    <div style={{ padding: '8px 14px', background: '#f8fafc', borderBottom: '1px solid #e2e8f0', fontSize: '0.82rem', fontWeight: 600, color: '#334155', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <span>Documents prêts à être transmis ({legalDocs.length}/5)</span>
                      <button
                        type="button"
                        onClick={() => setLegalDocs([])}
                        style={{ background: 'transparent', border: 'none', color: '#ef4444', cursor: 'pointer', fontSize: '0.78rem', fontWeight: 600 }}
                      >
                        Tout supprimer
                      </button>
                    </div>
                    <ul style={{ listStyle: 'none', margin: 0, padding: 0 }}>
                      {legalDocs.map((file, idx) => (
                        <li
                          key={idx}
                          style={{
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                            padding: '10px 14px',
                            borderBottom: idx < legalDocs.length - 1 ? '1px solid #f1f5f9' : 'none',
                            fontSize: '0.85rem',
                          }}
                        >
                          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', overflow: 'hidden' }}>
                            <span style={{ fontSize: '1.25rem' }}>
                              <DetailIcon name={file.name.toLowerCase().endsWith('.pdf') ? 'file' : 'image'} size={20} />
                            </span>
                            <div style={{ display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
                              <span style={{ fontWeight: 600, color: '#1e293b', whiteSpace: 'nowrap', textOverflow: 'ellipsis', overflow: 'hidden', maxWidth: '240px' }}>
                                {file.name}
                              </span>
                              <span style={{ fontSize: '0.75rem', color: '#64748b' }}>
                                {(file.size / (1024 * 1024)).toFixed(2)} Mo • Document {idx + 1} sur 5
                              </span>
                            </div>
                          </div>
                          <button
                            type="button"
                            onClick={() => handleRemoveLegalDoc(idx)}
                            style={{
                              background: '#fee2e2',
                              border: 'none',
                              color: '#b91c1c',
                              borderRadius: '6px',
                              padding: '5px 10px',
                              cursor: 'pointer',
                              fontSize: '0.78rem',
                              fontWeight: 600,
                              display: 'flex',
                              alignItems: 'center',
                              gap: '4px',
                            }}
                            title="Retirer ce document"
                          >
                            ✕ Retirer
                          </button>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            </div>
          )}

          <button type="submit" disabled={loading} className="auth-btn">
            {loading ? (statusText || 'Upload en cours...') : "S'inscrire"}
          </button>
        </form>
        )}

        <div className="auth-link">
          <span>Déjà un compte ? </span>
          <Link to="/login" className="link-highlight">
            Se connecter
          </Link>
        </div>
      </div>
    </div>
  );
};

export default RegisterPage;
