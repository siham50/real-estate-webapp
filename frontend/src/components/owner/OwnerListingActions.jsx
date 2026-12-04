import React, { useId, useRef } from 'react';

export default function OwnerListingActions({ name, onReviews, onEdit, onArchive, onDelete, archived, busy, residence }) {
  const dialogRef = useRef(null);
  const titleId = useId();
  const run = action => {
    dialogRef.current?.close();
    action?.();
  };

  return <div className="owner-actions">
    <button type="button" className="owner-actions-trigger" aria-label={`Plus d’actions pour ${name}`} aria-haspopup="dialog" onClick={() => dialogRef.current?.showModal()}>Plus</button>
    <dialog ref={dialogRef} className="account-confirm-dialog owner-actions-dialog" aria-labelledby={titleId}>
      <div className="owner-actions-dialog-header">
        <div><h2 id={titleId}>Actions de l’annonce</h2><p>{name}</p></div>
        <button type="button" className="owner-actions-close" aria-label="Fermer" onClick={() => dialogRef.current?.close()}>×</button>
      </div>
      <div className="owner-actions-menu">
        {onReviews && <button type="button" onClick={() => run(onReviews)}>{residence ? 'Avis des biens' : 'Avis'}</button>}
        {onEdit && <button type="button" onClick={() => run(onEdit)}>Modifier</button>}
        <button type="button" disabled={busy} onClick={() => run(onArchive)}>{archived ? 'Désarchiver' : 'Archiver'}</button>
        <button type="button" className="owner-actions-delete" disabled={busy} onClick={() => run(onDelete)}>Supprimer</button>
      </div>
    </dialog>
  </div>;
}
