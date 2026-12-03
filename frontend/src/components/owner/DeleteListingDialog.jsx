import React, { useEffect, useRef } from 'react';

export default function DeleteListingDialog({ name, onCancel, onConfirm, busy }) {
  const ref = useRef(null);
  useEffect(() => { const dialog = ref.current; dialog.showModal(); return () => { if (dialog.open) dialog.close(); }; }, []);
  return <dialog ref={ref} className="account-confirm-dialog" aria-labelledby="delete-listing-title" aria-describedby="delete-listing-description" onCancel={event => { event.preventDefault(); if (!busy) onCancel(); }}>
    <h2 id="delete-listing-title">Supprimer cette annonce ?</h2>
    <p id="delete-listing-description">L’annonce « {name} » sera supprimée de votre espace et ne sera plus visible publiquement.</p>
    <div className="agency-modal-actions">
      <button type="button" className="agency-btn-cancel" disabled={busy} onClick={onCancel} autoFocus>Annuler</button>
      <button type="button" className="owner-confirm-delete" disabled={busy} onClick={onConfirm}>{busy ? 'Suppression…' : 'Supprimer'}</button>
    </div>
  </dialog>;
}
