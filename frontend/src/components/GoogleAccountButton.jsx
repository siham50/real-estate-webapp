import React, { useEffect, useRef, useState } from 'react';
import { getGoogleConfig } from '../services/api';
import { useLanguage } from '../context/LanguageContext';

let sdkPromise;
function loadGoogle() {
  if (window.google?.accounts?.id) return Promise.resolve(window.google.accounts.id);
  if (!sdkPromise) {
    sdkPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://accounts.google.com/gsi/client?hl=fr';
      script.async = true;
      script.onload = () => resolve(window.google.accounts.id);
      script.onerror = () => {
        script.remove();
        sdkPromise = undefined;
        reject(new Error('Le sélecteur de compte Google est indisponible.'));
      };
      document.head.appendChild(script);
    });
  }
  return sdkPromise;
}

export default function GoogleAccountButton({ signup = false, nonce, onCredential }) {
  const { language, t } = useLanguage();
  const container = useRef(null);
  const handler = useRef(onCredential);
  const [unavailable, setUnavailable] = useState('');
  useEffect(() => { handler.current = onCredential; }, [onCredential]);
  useEffect(() => {
    let active = true;
    async function render() {
      const { clientId, registrationEnabled } = await getGoogleConfig();
      if (!active) return;
      if (!clientId || (signup && !registrationEnabled)) {
        setUnavailable(signup ? t('googleRegisterUnavailable') : t('googleLoginUnavailable'));
        return;
      }
      const google = await loadGoogle();
      if (!active) return;
      google.initialize({
        client_id: clientId,
        auto_select: false,
        nonce,
        callback: ({ credential }) => { if (active && credential) handler.current(credential); },
      });
      setUnavailable('');
      container.current.replaceChildren();
      google.renderButton(container.current, {
        type: 'standard', theme: 'outline', size: 'large', shape: 'pill',
        text: signup ? 'signup_with' : 'signin_with', locale: language,
      });
    }
    render().catch(() => { if (active) setUnavailable(t('googleUnavailable')); });
    return () => { active = false; };
  }, [signup, nonce, language]);

  return (
    <div style={{ display: 'grid', justifyItems: 'center', marginBottom: '1rem' }}>
      <div ref={container} />
      {unavailable && <small role="status">{unavailable}</small>}
    </div>
  );
}
