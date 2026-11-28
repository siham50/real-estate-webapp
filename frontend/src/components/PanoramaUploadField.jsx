import React from 'react';

export const validatePanoramas = async files => {
  if (files.length > 3) throw new Error('Vous pouvez ajouter au maximum trois photos 360°.');
  for (const file of files) {
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 15 * 1024 * 1024) throw new Error('Chaque photo 360° doit être un JPEG ou PNG de 15 Mo maximum.');
    const url = URL.createObjectURL(file);
    try {
      const image = new Image(); image.src = url; await image.decode();
      if (image.naturalWidth < 512 || image.naturalWidth > 12000 || image.naturalHeight < 256 || image.naturalHeight > 6000 || Math.abs(image.naturalWidth / image.naturalHeight - 2) > 0.05) throw new Error('Chaque photo 360° doit être équirectangulaire au format 2:1 (512 × 256 à 12 000 × 6 000 pixels).');
    } finally { URL.revokeObjectURL(url); }
  }
};

export default function PanoramaUploadField({ onChange }) {
  return <div className="agency-field-group"><label htmlFor="create-panoramas">Photos 360° facultatives (3 maximum)</label><input id="create-panoramas" type="file" accept="image/jpeg,image/png" multiple onChange={e => onChange(Array.from(e.target.files || []))} /><small>Photos panoramiques équirectangulaires 2:1, JPEG ou PNG, 15 Mo maximum par photo.</small></div>;
}
