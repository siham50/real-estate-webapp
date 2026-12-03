import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { updateProfile, getUserProfile, deactivateAccount, reactivateAccount, deleteOwnAccount } from '../../services/api';
import { useNavigate } from 'react-router-dom';
import ChangePasswordForm from './ChangePasswordForm';
import ChangeEmailForm from './ChangeEmailForm';
import DeactivateDialog from './DeactivateDialog';

const EditProfileForm = ({ onProfileUpdated }) => {
  const { user, updateUser, updateUserState, logout } = useAuth();
  const navigate = useNavigate();
  const [deactivating, setDeactivating] = useState(false);
  const [deactivationError, setDeactivationError] = useState('');
  const [showDeactivateDialog, setShowDeactivateDialog] = useState(false);
  const [reactivating, setReactivating] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [deletionError, setDeletionError] = useState('');

  const handleDelete = async () => {
    if (!window.confirm('Supprimer définitivement votre compte ? Vos annonces ne seront plus visibles et vos conversations seront supprimées pour tous les participants. Les réservations seront conservées avec une identité anonymisée. Cette action est irréversible. Les fichiers téléversés restent stockés sur le serveur.')) return;
    setDeleting(true);
    setDeletionError('');
    try {
      await deleteOwnAccount();
      logout();
      navigate('/login', { replace: true, state: { successMessage: 'Votre compte a été supprimé.' } });
    } catch (error) {
      setDeletionError(error.response?.data?.message || 'Impossible de supprimer votre compte. Veuillez réessayer.');
      setDeleting(false);
    }
  };

  const handleDeactivate = async () => {
    setDeactivating(true);
    setDeactivationError('');
    try {
      await deactivateAccount();
      logout();
      navigate('/login', { replace: true, state: { successMessage: 'Votre compte est désactivé. Vous pouvez vous reconnecter et le réactiver depuis votre profil.' } });
    } catch (error) {
      setShowDeactivateDialog(false);
      setDeactivationError(error.response?.data?.message || 'Impossible de désactiver votre compte. Veuillez réessayer.');
      setDeactivating(false);
    }
  };

  const handleReactivate = async () => {
    setReactivating(true);
    setDeactivationError('');
    try {
      const updated = await reactivateAccount();
      updateUserState(updated);
    } catch (error) {
      setDeactivationError(error.response?.data?.message || 'Impossible de réactiver votre compte. Veuillez réessayer.');
    } finally {
      setReactivating(false);
    }
  };

  const isAgency = user?.role === 'PROFESSIONAL' || user?.role === 'AGENCE';

  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [rcNumber, setRcNumber] = useState('');
  const [iceNumber, setIceNumber] = useState('');

  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', message: '' });
  const [securityAction, setSecurityAction] = useState(null);

  // Pré-remplissage de tous les champs avec les données actuelles de l'utilisateur (AuthContext)
  useEffect(() => {
    if (user) {
      setFirstName(user.firstName || '');
      setLastName(user.lastName || '');
      setEmail(user.email || '');
      setPhone(user.phone || '');
      setCompanyName(user.companyName || '');
      setRcNumber(user.rcNumber || '');
      setIceNumber(user.iceNumber || '');
    }
  }, [user]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!user?.id) return;

    setSaving(true);
    setFeedback({ type: '', message: '' });

    try {
      const payload = {
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
        phone: phone.trim(),
      };

      if (isAgency) {
        payload.companyName = companyName.trim();
        payload.rcNumber = rcNumber.trim();
        payload.iceNumber = iceNumber.trim();
      }

      // Appel de l'endpoint PUT /api/users/{id}/profile
      const updatedUser = await updateProfile(user.id, payload);

      // Mise à jour immédiate des états locaux du formulaire
      if (updatedUser) {
        setFirstName(updatedUser.firstName || firstName);
        setLastName(updatedUser.lastName || lastName);
        setEmail(updatedUser.email || email);
        setPhone(updatedUser.phone || phone);
        if (updatedUser.companyName !== undefined) setCompanyName(updatedUser.companyName || '');
        if (updatedUser.rcNumber !== undefined) setRcNumber(updatedUser.rcNumber || '');
        if (updatedUser.iceNumber !== undefined) setIceNumber(updatedUser.iceNumber || '');
      }

      // Mise à jour du AuthContext et du localStorage pour refléter les données sans rechargement
      const updateFn = updateUser || updateUserState;
      if (updateFn) {
        updateFn(updatedUser);
      }

      // Rechargement synchronisé depuis le backend en cas d'informations additionnelles
      try {
        const freshProfile = await getUserProfile(user.id);
        if (freshProfile && updateFn) {
          updateFn(freshProfile);
          if (freshProfile.firstName) setFirstName(freshProfile.firstName);
          if (freshProfile.lastName) setLastName(freshProfile.lastName);
          if (freshProfile.email) setEmail(freshProfile.email);
          if (freshProfile.phone) setPhone(freshProfile.phone);
          if (freshProfile.companyName !== undefined) setCompanyName(freshProfile.companyName || '');
          if (freshProfile.rcNumber !== undefined) setRcNumber(freshProfile.rcNumber || '');
          if (freshProfile.iceNumber !== undefined) setIceNumber(freshProfile.iceNumber || '');
        }
      } catch {
        // En cas d'erreur de requête additionnelle, updatedUser est déjà appliqué
      }

      setFeedback({
        type: 'success',
        message: 'Vos informations ont été enregistrées et mises à jour avec succès.',
      });

      if (onProfileUpdated) {
        onProfileUpdated(updatedUser);
      }
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err.message || 'Une erreur est survenue lors de la mise à jour du profil.',
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="edit-profile-form-wrapper">
      {feedback.message && (
        <div
          className={`auth-alert ${feedback.type === 'success' ? 'auth-alert-success' : 'auth-alert-error'}`}
          style={{ marginBottom: '18px' }}
        >
          {feedback.message}
        </div>
      )}

      <form onSubmit={handleSubmit} className="profile-form">
        {/* Champs spécifiques aux Agences */}
        {isAgency && (
          <>
            <div className="form-group">
              <label htmlFor="companyName">Raison sociale / Nom de l'agence *</label>
              <input
                id="companyName"
                type="text"
                required
                className="input-field"
                placeholder="Ex: Atlas Immobilier SARL"
                value={companyName}
                onChange={(e) => setCompanyName(e.target.value)}
              />
            </div>

            <div className="form-row-2">
              <div className="form-group">
                <label htmlFor="rcNumber">Registre du Commerce (RC) *</label>
                <input
                  id="rcNumber"
                  type="text"
                  required
                  className="input-field"
                  placeholder="Ex: RC-12345"
                  value={rcNumber}
                  onChange={(e) => setRcNumber(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="iceNumber">Identifiant Entreprise (ICE) *</label>
                <input
                  id="iceNumber"
                  type="text"
                  required
                  className="input-field"
                  placeholder="Ex: 001234567000089"
                  value={iceNumber}
                  onChange={(e) => setIceNumber(e.target.value)}
                />
              </div>
            </div>
          </>
        )}

        {/* Informations Personnelles (Responsable ou Client) */}
        <div className="form-row-2">
          <div className="form-group">
            <label htmlFor="firstName">
              {isAgency ? 'Prénom du responsable *' : 'Prénom *'}
            </label>
            <input
              id="firstName"
              type="text"
              required
              className="input-field"
              value={firstName}
              onChange={(e) => setFirstName(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="lastName">
              {isAgency ? 'Nom du responsable *' : 'Nom *'}
            </label>
            <input
              id="lastName"
              type="text"
              required
              className="input-field"
              value={lastName}
              onChange={(e) => setLastName(e.target.value)}
            />
          </div>
        </div>

        {/* Téléphone */}
        <div className="form-group">
          <label htmlFor="phone">Numéro de téléphone *</label>
          <input
            id="phone"
            type="tel"
            required
            className="input-field"
            placeholder="Ex: +212 600-000000"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
          />
        </div>

        {/* Email modifiable */}
        <div className="form-group">
          <label htmlFor="email">Adresse email *</label>
          <input
            id="email"
            type="email"
            required
            className="input-field"
            placeholder="Ex: exemple@domaine.com"
            value={email}
            readOnly
            onChange={(e) => setEmail(e.target.value)}
          />
        </div>

        <button
          type="submit"
          disabled={saving}
          className="btn-urbanet-primary"
          style={{ width: '100%', marginTop: '8px' }}
        >
          {saving ? 'Enregistrement en cours...' : 'Enregistrer les modifications'}
        </button>
      </form>
      {securityAction !== 'password' && <ChangeEmailForm onActiveChange={active => setSecurityAction(active ? 'email' : null)} />}
      {securityAction !== 'email' && <ChangePasswordForm onActiveChange={active => setSecurityAction(active ? 'password' : null)} />}
      <section className="account-deactivation">
        <h3>{user?.voluntarilyDeactivated ? 'Compte désactivé' : 'Désactiver mon compte'}</h3>
        <p>{user?.voluntarilyDeactivated ? 'Vos annonces sont masquées. Réactivez votre compte pour les rendre à nouveau visibles.' : 'Vos annonces seront masquées. Vous pourrez vous connecter et réactiver votre compte depuis votre profil.'}</p>
        {deactivationError && <p role="alert" className="auth-alert auth-alert-error">{deactivationError}</p>}
        {user?.voluntarilyDeactivated ? <button type="button" className="btn-urbanet-primary" disabled={reactivating} onClick={handleReactivate}>
          {reactivating ? 'Réactivation en cours...' : 'Réactiver mon compte'}
        </button> : <button type="button" className="btn-profile-logout" disabled={deactivating} onClick={() => setShowDeactivateDialog(true)}>
          Désactiver mon compte
        </button>}
      </section>
      {showDeactivateDialog && <DeactivateDialog busy={deactivating} onCancel={() => setShowDeactivateDialog(false)} onConfirm={handleDeactivate} />}
      <section className="account-deactivation">
        <h3>Supprimer mon compte</h3>
        <p>Cette action est définitive. Vos annonces seront masquées et vos conversations supprimées pour tous les participants.</p>
        {deletionError && <p role="alert" className="auth-alert auth-alert-error">{deletionError}</p>}
        <button type="button" className="btn-profile-logout" disabled={deleting} onClick={handleDelete}>
          {deleting ? 'Suppression en cours...' : 'Supprimer mon compte'}
        </button>
      </section>
    </div>
  );
};

export default EditProfileForm;
