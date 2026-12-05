import React, { useEffect, useRef, useState } from 'react';

export default function ProfilePhotoCropper({ file, onCancel, onConfirm }) {
  const dialog = useRef(null);
  const canvas = useRef(null);
  const image = useRef(null);
  const [ready, setReady] = useState(false);
  const [error, setError] = useState('');
  const [zoom, setZoom] = useState(1);
  const [horizontal, setHorizontal] = useState(50);
  const [vertical, setVertical] = useState(50);

  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    const url = URL.createObjectURL(file);
    const loaded = new Image();
    loaded.onload = () => {
      if (loaded.naturalWidth * loaded.naturalHeight > 25000000) { setError('Les dimensions de cette image sont trop grandes.'); return; }
      image.current = loaded; setReady(true);
    };
    loaded.onerror = () => setError('Impossible de lire cette image.');
    loaded.src = url;
    return () => { loaded.onload = null; loaded.onerror = null; URL.revokeObjectURL(url); if (element.open) element.close(); };
  }, [file]);

  useEffect(() => {
    if (!ready || !image.current || !canvas.current) return;
    const img = image.current;
    const size = Math.min(img.naturalWidth, img.naturalHeight) / zoom;
    const x = (img.naturalWidth - size) * horizontal / 100;
    const y = (img.naturalHeight - size) * vertical / 100;
    const ctx = canvas.current.getContext('2d');
    ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, 512, 512);
    ctx.drawImage(img, x, y, size, size, 0, 0, 512, 512);
  }, [ready, zoom, horizontal, vertical]);

  const confirm = () => {
    canvas.current.toBlob(blob => {
      if (!blob) { setError('Impossible de préparer cette photo.'); return; }
      onConfirm(new File([blob], 'photo-profil.jpg', { type: 'image/jpeg' }));
    }, 'image/jpeg', .9);
  };

  return <dialog ref={dialog} className="account-confirm-dialog photo-crop-dialog" aria-labelledby="photo-crop-title" onCancel={event => { event.preventDefault(); onCancel(); }}>
    <h2 id="photo-crop-title">Ajuster la photo de profil</h2>
    <p>Choisissez la partie qui apparaîtra dans le cercle.</p>
    <canvas ref={canvas} width="512" height="512" className="photo-crop-preview" aria-label="Aperçu de la photo de profil" />
    {error && <p role="alert" className="photo-crop-error">{error}</p>}
    <div className="photo-crop-controls">
      <label>Zoom<input type="range" min="1" max="3" step="0.05" value={zoom} disabled={!ready} onChange={event => setZoom(Number(event.target.value))}/></label>
      <label>Position horizontale<input type="range" min="0" max="100" value={horizontal} disabled={!ready} onChange={event => setHorizontal(Number(event.target.value))}/></label>
      <label>Position verticale<input type="range" min="0" max="100" value={vertical} disabled={!ready} onChange={event => setVertical(Number(event.target.value))}/></label>
    </div>
    <div className="agency-modal-actions"><button type="button" className="agency-btn-cancel" onClick={onCancel}>Annuler</button><button type="button" className="agency-btn-submit" disabled={!ready || Boolean(error)} onClick={confirm}>Utiliser cette photo</button></div>
  </dialog>;
}
