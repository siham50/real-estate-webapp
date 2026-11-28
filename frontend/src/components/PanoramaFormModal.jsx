import React, { useState } from 'react';
import { createPortal } from 'react-dom';
import { uploadPanorama, removePanorama } from '../services/api';

export default function PanoramaFormModal({ listing, type, onClose, onUpdated }) {
  const [file, setFile] = useState(null);
  const [slot, setSlot] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const save = async (event) => {
    event.preventDefault();
    if (!file) { setError('Sélectionnez une photo panoramique.'); return; }
    if (file.size > 15 * 1024 * 1024) { setError('La photo ne doit pas dépasser 15 Mo.'); return; }
    setBusy(true); setError('');
    try { onUpdated(await uploadPanorama(type, listing.id, file, slot)); onClose(); }
    catch (err) { setError(err.message); } finally { setBusy(false); }
  };
  const remove = async () => {
    if (!window.confirm('Retirer la photo 360° de cette annonce ?')) return;
    setBusy(true); setError('');
    try { onUpdated(await removePanorama(type, listing.id, slot)); onClose(); }
    catch (err) { setError(err.message); } finally { setBusy(false); }
  };
  return createPortal(<div className="agency-modal-overlay">
    <div className="agency-modal-card" role="dialog" aria-modal="true" aria-labelledby="panorama-form-title">
      <div className="agency-modal-header"><h2 id="panorama-form-title" className="agency-modal-title">Photo 360° — {listing.title || listing.name}</h2><button type="button" className="agency-modal-close" onClick={onClose} disabled={busy} aria-label="Fermer">×</button></div>
      <form onSubmit={save} className="agency-modal-form">
        <p>Ajoutez une photo panoramique équirectangulaire 360° au format 2:1, en JPEG ou PNG (15 Mo maximum). Elle sera visible sur l’annonce.</p>
        <div className="agency-field-group"><label htmlFor="panorama-slot">Emplacement</label><select id="panorama-slot" value={slot} onChange={e => setSlot(Number(e.target.value))}>{[listing.panoramaUrl, listing.panoramaUrl2, listing.panoramaUrl3].map((url, index) => <option key={index} value={index}>Photo {index + 1} {url ? '(ajoutée)' : '(libre)'}</option>)}</select></div>
        {error && <div className="agency-alert-error" role="alert">{error}</div>}
        <div className="agency-field-group"><label htmlFor="panorama-file">Photo 360°</label><input id="panorama-file" type="file" accept="image/jpeg,image/png" onChange={e => setFile(e.target.files?.[0] || null)} disabled={busy} /></div>
        <div className="agency-modal-actions">
          {[listing.panoramaUrl, listing.panoramaUrl2, listing.panoramaUrl3][slot] && <button type="button" className="agency-btn-cancel" disabled={busy} onClick={remove}>Retirer la photo</button>}
          <button type="button" className="agency-btn-cancel" disabled={busy} onClick={onClose}>Annuler</button>
          <button type="submit" className="agency-btn-submit" disabled={busy || !file}>{busy ? 'Enregistrement...' : 'Enregistrer'}</button>
        </div>
      </form>
    </div>
  </div>, document.body);
}
