import React, { useEffect, useRef } from 'react';

export default function DeactivateDialog({ onCancel, onConfirm, busy }) {
  const dialog = useRef(null);
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => { if (element.open) element.close(); };
  }, []);

  return <dialog ref={dialog} className="account-confirm-dialog" aria-labelledby="deactivate-title"
    aria-describedby="deactivate-description" onCancel={event => { event.preventDefault(); if (!busy) onCancel(); }}>
    <h2 id="deactivate-title">Désactiver votre compte ?</h2>
    <p id="deactivate-description">Vos biens et résidences ne seront plus visibles. Vous pourrez toujours vous connecter et réactiver votre compte depuis votre profil.</p>
    <div className="agency-modal-actions">
      <button type="button" className="agency-btn-cancel" disabled={busy} onClick={onCancel} autoFocus>Annuler</button>
      <button type="button" className="agency-btn-submit" disabled={busy} onClick={onConfirm}>{busy ? 'Désactivation...' : 'Désactiver mon compte'}</button>
    </div>
  </dialog>;
}
