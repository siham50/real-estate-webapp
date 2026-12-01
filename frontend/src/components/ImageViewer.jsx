import React, { useEffect, useRef } from 'react';

export default function ImageViewer({ src, alt, onClose }) {
  const dialog = useRef(null);

  useEffect(() => {
    dialog.current.showModal();
  }, []);

  return (
    <dialog ref={dialog} className="image-viewer" aria-label="Photo en plein écran"
      onClose={onClose} onClick={(event) => {
        if (event.target === event.currentTarget) event.currentTarget.close();
      }}>
      <button type="button" className="image-viewer-close" aria-label="Fermer la photo"
        onClick={() => dialog.current.close()}>×</button>
      <img src={src} alt={alt} />
    </dialog>
  );
}
