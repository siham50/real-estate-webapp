import React, { useEffect, useRef, useState } from 'react';
import { getImageUrl } from '../utils/imageUtils';

export default function PanoramaViewer({ url, title }) {
  const mountRef = useRef(null);
  const controlsRef = useRef(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let disposed = false;
    let cleanup = () => {};
    setError(''); setLoading(true);
    (async () => {
      try {
        const THREE = await import('three');
        const container = mountRef.current;
        if (disposed || !container) return;
        const renderer = new THREE.WebGLRenderer({ antialias: true });
        renderer.xr.enabled = true;
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
        renderer.outputColorSpace = THREE.SRGBColorSpace;
        renderer.domElement.style.cssText = 'display:block;width:100%;height:100%;touch-action:none;cursor:grab';
        container.appendChild(renderer.domElement);
        let vrButton = null;
        if (navigator.xr && window.isSecureContext) {
          navigator.xr.isSessionSupported('immersive-vr').then(async supported => {
            if (!supported || disposed) return;
            const { XRButton } = await import('three/addons/webxr/XRButton.js');
            if (disposed) return;
            vrButton = XRButton.createButton(renderer);
            vrButton.style.position = 'absolute'; vrButton.style.bottom = '12px'; vrButton.style.left = '12px';
            vrButton.style.width = 'auto';
            container.appendChild(vrButton);
          }).catch(() => {});
        }
        const scene = new THREE.Scene();
        const camera = new THREE.PerspectiveCamera(75, 1, 0.1, 1100);
        const geometry = new THREE.SphereGeometry(500, 60, 40);
        geometry.scale(-1, 1, 1);
        const material = new THREE.MeshBasicMaterial();
        material.visible = false;
        scene.add(new THREE.Mesh(geometry, material));
        let yaw = 0, pitch = 0, last = null;
        const render = () => {
          pitch = Math.max(-85, Math.min(85, pitch));
          const phi = THREE.MathUtils.degToRad(90 - pitch);
          const theta = THREE.MathUtils.degToRad(yaw);
          camera.lookAt(500 * Math.sin(phi) * Math.cos(theta), 500 * Math.cos(phi), 500 * Math.sin(phi) * Math.sin(theta));
          renderer.render(scene, camera);
        };
        renderer.xr.addEventListener('sessionstart', () => renderer.setAnimationLoop(() => renderer.render(scene, camera)));
        renderer.xr.addEventListener('sessionend', () => { renderer.setAnimationLoop(null); render(); });
        const resize = () => {
          const { clientWidth, clientHeight } = container;
          if (!clientWidth || !clientHeight) return;
          camera.aspect = clientWidth / clientHeight;
          camera.updateProjectionMatrix();
          renderer.setSize(clientWidth, clientHeight, false);
          render();
        };
        controlsRef.current = (dx, dy, zoom = 0) => {
          yaw += dx; pitch += dy;
          camera.fov = Math.max(40, Math.min(100, camera.fov + zoom));
          camera.updateProjectionMatrix(); render();
        };
        const down = e => { last = { x: e.clientX, y: e.clientY }; renderer.domElement.setPointerCapture(e.pointerId); renderer.domElement.style.cursor = 'grabbing'; };
        const move = e => { if (!last) return; controlsRef.current?.((last.x - e.clientX) * 0.2, (e.clientY - last.y) * 0.2); last = { x: e.clientX, y: e.clientY }; };
        const up = () => { last = null; renderer.domElement.style.cursor = 'grab'; };
        renderer.domElement.addEventListener('pointerdown', down);
        renderer.domElement.addEventListener('pointermove', move);
        renderer.domElement.addEventListener('pointerup', up);
        renderer.domElement.addEventListener('pointercancel', up);
        const observer = new ResizeObserver(resize);
        observer.observe(container);
        const texture = new THREE.TextureLoader().load(getImageUrl(url), loaded => {
          if (disposed) { loaded.dispose(); return; }
          if (loaded.image.width > renderer.capabilities.maxTextureSize || loaded.image.height > renderer.capabilities.maxTextureSize) {
            setError("Cette photo est trop grande pour votre appareil. Essayez sur un autre appareil."); setLoading(false); return;
          }
          loaded.colorSpace = THREE.SRGBColorSpace;
          material.map = loaded; material.visible = true; material.needsUpdate = true;
          setLoading(false); resize();
        }, undefined, () => { if (!disposed) { setLoading(false); setError('Impossible de charger la photo 360°.'); } });
        resize();
        cleanup = () => {
          controlsRef.current = null; observer.disconnect(); renderer.setAnimationLoop(null); renderer.xr.getSession()?.end(); texture.dispose(); material.dispose(); geometry.dispose(); renderer.dispose(); vrButton?.remove();
          renderer.domElement.removeEventListener('pointerdown', down); renderer.domElement.removeEventListener('pointermove', move);
          renderer.domElement.removeEventListener('pointerup', up); renderer.domElement.removeEventListener('pointercancel', up);
          renderer.domElement.remove();
        };
      } catch { if (!disposed) { setLoading(false); setError("Votre navigateur ne peut pas afficher la visite 360°."); } }
    })();
    return () => { disposed = true; cleanup(); };
  }, [url]);

  return <div className="panorama-viewer">
    <div className="panorama-canvas" ref={mountRef} role="img" aria-label={`Vue panoramique 360° : ${title}`} />
    {loading && !error && <p className="panorama-feedback">Chargement de la photo 360°...</p>}
    {error && <p className="panorama-feedback" role="alert">{error}</p>}
    <p className="panorama-help">Glissez la photo pour regarder autour de vous, ou utilisez les commandes.</p>
    <div className="panorama-controls" aria-label="Commandes de la vue 360 degrés">
      <button type="button" onClick={() => controlsRef.current?.(-15, 0)} aria-label="Tourner à gauche">←</button>
      <button type="button" onClick={() => controlsRef.current?.(15, 0)} aria-label="Tourner à droite">→</button>
      <button type="button" onClick={() => controlsRef.current?.(0, 15)} aria-label="Regarder en haut">↑</button>
      <button type="button" onClick={() => controlsRef.current?.(0, -15)} aria-label="Regarder en bas">↓</button>
      <button type="button" onClick={() => controlsRef.current?.(0, 0, -10)} aria-label="Zoom avant">+</button>
      <button type="button" onClick={() => controlsRef.current?.(0, 0, 10)} aria-label="Zoom arrière">−</button>
    </div>
  </div>;
}
