import React, { useEffect, useRef } from 'react';

export default function ArchiveListingDialog({ name, archived, busy, onCancel, onConfirm }) {
  const ref = useRef(null);
  useEffect(() => { const dialog = ref.current; dialog.showModal(); return () => { if (dialog.open) dialog.close(); }; }, []);
  return <dialog ref={ref} className="account-confirm-dialog" aria-labelledby="archive-listing-title" aria-describedby="archive-listing-description" onCancel={event => { event.preventDefault(); if (!busy) onCancel(); }}>
    <h2 id="archive-listing-title">{archived ? 'Désarchiver cette annonce ?' : 'Archiver cette annonce ?'}</h2>
    <p id="archive-listing-description">{archived ? `L’annonce « ${name} » sera retirée de vos archives.` : `L’annonce « ${name} » ne sera plus visible publiquement. Vous pourrez la désarchiver plus tard.`}</p>
    <div className="agency-modal-actions">
      <button type="button" className="agency-btn-cancel" disabled={busy} onClick={onCancel} autoFocus>Annuler</button>
      <button type="button" className="owner-confirm-archive" disabled={busy} onClick={onConfirm}>{busy ? 'En cours…' : archived ? 'Désarchiver' : 'Archiver'}</button>
    </div>
  </dialog>;
}
