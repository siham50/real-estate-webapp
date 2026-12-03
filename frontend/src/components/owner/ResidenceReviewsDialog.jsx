import React, { useEffect, useRef, useState } from 'react';
import PropertyReviewsModal from '../property/PropertyReviewsModal';

export default function ResidenceReviewsDialog({ residence, properties, onClose }) {
  const ref = useRef(null);
  const [selected, setSelected] = useState(null);
  useEffect(() => { const dialog = ref.current; dialog.showModal(); return () => { if (dialog.open) dialog.close(); }; }, []);
  return <>
    <dialog ref={ref} className="account-confirm-dialog residence-reviews-dialog" aria-labelledby="residence-reviews-title" onCancel={event => { event.preventDefault(); onClose(); }}>
      <h2 id="residence-reviews-title">Avis des biens · {residence.name}</h2>
      <p>Sélectionnez un de vos biens associés pour consulter ses avis.</p>
      {properties.length ? <div className="residence-review-properties">{properties.map(property => <button type="button" key={property.id} onClick={() => setSelected(property)}>{property.title}<span aria-hidden="true">→</span></button>)}</div> : <p>Aucun de vos biens n’est associé à cette résidence.</p>}
      <div className="agency-modal-actions"><button type="button" className="agency-btn-cancel" onClick={onClose}>Fermer</button></div>
      {selected && <PropertyReviewsModal property={selected} onClose={() => setSelected(null)}/>}
    </dialog>
  </>;
}
