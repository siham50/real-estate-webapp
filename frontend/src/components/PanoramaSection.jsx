import React, { useState } from 'react';
import PanoramaViewer from './PanoramaViewer';
import { getImageUrl } from '../utils/imageUtils';

export default function PanoramaSection({ url, urls, title }) {
  const [open, setOpen] = useState(false);
  const [selected, setSelected] = useState(0);
  const images = (urls || [url]).filter(Boolean);
  if (!images.length) return null;
  return <section className="panorama-section">
    <h3>Découvrir en 360°</h3>
    <p>Explorez la photo panoramique de cette annonce.</p>
    <button type="button" className="btn-urbanet-primary" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Fermer la vue 360°' : 'Ouvrir la vue 360°'}</button>
    <div className="panorama-controls" style={{ marginTop: 12 }}>{images.map((image, index) => <button type="button" key={image} aria-label={`Afficher la photo 360° ${index + 1}`} aria-pressed={open && index === selected} onClick={() => { setSelected(index); setOpen(true); }}><img src={getImageUrl(image)} alt="" style={{ width: 80, height: 48, objectFit: 'cover', borderRadius: 5, display: 'block' }} /><span>360° {index + 1}</span></button>)}</div>
    {open && <PanoramaViewer url={images[selected] || images[0]} title={title} />}
  </section>;
}
