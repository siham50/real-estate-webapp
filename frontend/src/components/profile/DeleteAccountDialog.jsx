import React, { useEffect, useRef } from 'react';

export default function DeleteAccountDialog({ onCancel, onConfirm, busy }) {
  const dialog = useRef(null);
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => { if (element.open) element.close(); };
  }, []);

  return <dialog ref={dialog} className="account-confirm-dialog" aria-labelledby="delete-account-title"
    aria-describedby="delete-account-description" onCancel={event => { event.preventDefault(); if (!busy) onCancel(); }}>
    <h2 id="delete-account-title">Supprimer définitivement votre compte ?</h2>
    <p id="delete-account-description">Vos annonces ne seront plus visibles et vos conversations seront supprimées pour tous les participants. Les réservations seront conservées avec une identité anonymisée. Cette action est irréversible. Les fichiers téléversés restent stockés sur le serveur.</p>
    <div className="agency-modal-actions">
      <button type="button" className="agency-btn-cancel" disabled={busy} onClick={onCancel} autoFocus>Annuler</button>
      <button type="button" className="agency-btn-submit" disabled={busy} onClick={onConfirm}>{busy ? 'Suppression...' : 'Supprimer mon compte'}</button>
    </div>
  </dialog>;
}
