import React, { useEffect, useRef, useState } from 'react';

export default function ImageViewer({ src, images, initialIndex = 0, alt, onClose }) {
  const dialog = useRef(null);
  const photos = images?.length ? images : [src];
  const [index, setIndex] = useState(Math.min(Math.max(initialIndex, 0), photos.length - 1));

  useEffect(() => {
    dialog.current.showModal();
  }, []);

  return (
    <dialog ref={dialog} className="image-viewer" aria-label="Photo en plein écran"
      onClose={onClose} onKeyDown={(event) => {
        if (photos.length < 2) return;
        if (event.key === 'ArrowLeft') { event.preventDefault(); setIndex(i => (i - 1 + photos.length) % photos.length); }
        if (event.key === 'ArrowRight') { event.preventDefault(); setIndex(i => (i + 1) % photos.length); }
      }} onClick={(event) => {
        if (event.target === event.currentTarget) event.currentTarget.close();
      }}>
      <button type="button" className="image-viewer-close" aria-label="Fermer la photo"
        onClick={() => dialog.current.close()}>×</button>
      <img src={photos[index]} alt={alt} />
      {photos.length > 1 && <>
        <button type="button" className="image-viewer-nav image-viewer-prev" aria-label="Photo précédente" onClick={() => setIndex(i => (i - 1 + photos.length) % photos.length)}>‹</button>
        <button type="button" className="image-viewer-nav image-viewer-next" aria-label="Photo suivante" onClick={() => setIndex(i => (i + 1) % photos.length)}>›</button>
        <span className="image-viewer-counter" aria-live="polite">{index + 1} / {photos.length}</span>
      </>}
    </dialog>
  );
}
