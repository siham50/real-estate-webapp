import React, { useState } from 'react';

export default function ModerationReasonModal({ title, description, onCancel, onConfirm }) {
  const [reason, setReason] = useState('');
  return <div className="agency-modal-overlay">
    <div className="agency-modal-card" role="dialog" aria-modal="true" aria-labelledby="moderation-title">
      <div className="agency-modal-header"><h2 className="agency-modal-title" id="moderation-title">{title}</h2><button className="agency-modal-close" type="button" onClick={onCancel} aria-label="Fermer">×</button></div>
      <form className="agency-modal-form" onSubmit={e => { e.preventDefault(); if (reason.trim()) onConfirm(reason.trim()); }}>
        {description && <p>{description}</p>}
        <div className="agency-field-group"><label htmlFor="moderation-reason">Motif obligatoire</label><textarea id="moderation-reason" className="agency-input agency-textarea" rows="4" required autoFocus value={reason} onChange={e => setReason(e.target.value)} /></div>
        <div className="agency-modal-actions"><button className="agency-btn-cancel" type="button" onClick={onCancel}>Annuler</button><button className="agency-btn-submit" type="submit" disabled={!reason.trim()}>Confirmer</button></div>
      </form>
    </div>
  </div>;
}
