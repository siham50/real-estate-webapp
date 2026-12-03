import React, { useRef } from 'react';

export default function OwnerListingActions({ name, onReviews, onEdit, onArchive, onDelete, archived, busy, residence }) {
  const details = useRef(null);
  const run = action => { details.current?.removeAttribute('open'); action?.(); };
  return <details className="owner-actions" ref={details}>
    <summary aria-label={`Plus d’actions pour ${name}`}>Plus <span aria-hidden="true">⌄</span></summary>
    <div className="owner-actions-menu">
      {onReviews && <button type="button" onClick={() => run(onReviews)}>{residence ? 'Avis des biens' : 'Avis'}</button>}
      {onEdit && <button type="button" onClick={() => run(onEdit)}>Modifier</button>}
      <button type="button" disabled={busy} onClick={() => run(onArchive)}>{archived ? 'Désarchiver' : 'Archiver'}</button>
      <button type="button" className="owner-actions-delete" disabled={busy} onClick={() => run(onDelete)}>Supprimer</button>
    </div>
  </details>;
}
