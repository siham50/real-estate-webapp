import React, { useEffect, useRef } from 'react';
import { getImageUrl } from '../../utils/imageUtils';

export default function AdminUserDetailsModal({ user, onClose }) {
  const dialog = useRef(null);
  useEffect(() => { const element = dialog.current; element.showModal(); return () => { if (element.open) element.close(); }; }, []);
  const isAgency = ['PROFESSIONAL', 'AGENCE'].includes(user.role);
  const name = `${user.firstName || ''} ${user.lastName || ''}`.trim() || 'Utilisateur';
  const status = user.permanentlyDeleted ? 'Compte supprimé' : user.voluntarilyDeactivated ? 'Désactivé par l’utilisateur' : user.isActive === false ? 'Banni' : 'Actif';
  const rows = [['Nom complet', name], ['Type de compte', isAgency ? 'Agence' : user.role === 'ADMIN' ? 'Administrateur' : 'Client'], ...(isAgency ? [['Nom de l’agence', user.companyName], ['Registre de commerce', user.rcNumber], ['Identifiant entreprise', user.iceNumber]] : []), ['Adresse e-mail', user.email], ['Téléphone', user.phone], ['Statut', status], ['Identité vérifiée', user.isIdentityVerified ? 'Oui' : 'Non'], ...(user.banReason ? [['Motif du bannissement', user.banReason]] : []), ['Date d’inscription', user.createdAt ? new Date(user.createdAt).toLocaleDateString('fr-FR') : null]];
  return <dialog ref={dialog} className="account-confirm-dialog admin-user-details" aria-labelledby="admin-user-details-title" onCancel={event => { event.preventDefault(); onClose(); }}>
    <div className="admin-user-details-header"><div className="admin-user-details-avatar">{user.profileImageUrl ? <img src={getImageUrl(user.profileImageUrl)} alt="" /> : name.charAt(0).toUpperCase()}</div><div><h2 id="admin-user-details-title">Détails de l’utilisateur</h2><p>{isAgency ? user.companyName || name : name}</p></div><button type="button" className="admin-user-details-close" onClick={onClose} aria-label="Fermer">×</button></div>
    <dl className="admin-user-details-grid">{rows.map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value || 'Non renseigné'}</dd></div>)}</dl>
    <section className="admin-user-details-bio"><h3>Description du compte</h3><p>{user.bio?.trim() || 'Aucune description renseignée.'}</p></section>
    <div className="agency-modal-actions"><button type="button" className="agency-btn-cancel" onClick={onClose}>Fermer</button></div>
  </dialog>;
}
