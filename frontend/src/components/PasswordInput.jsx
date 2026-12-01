import React, { useState } from 'react';

export default function PasswordInput(props) {
  const [visible, setVisible] = useState(false);
  const isNewPassword = props.autoComplete === 'new-password' && !/confirm/i.test(props.id || props.name || '');
  return <div style={{ position: 'relative', width: '100%' }}>
    <div style={{ position: 'relative' }}>
    <input {...props} {...(isNewPassword ? { minLength: 8, pattern: '(?=.*\\p{Lu})(?=.*\\p{Ll})(?=.*[^\\p{L}\\p{N}\\s]).{8,}', title: 'Au moins 8 caractères, une majuscule, une minuscule et un caractère spécial.' } : {})} type={visible ? 'text' : 'password'} style={{ ...props.style, paddingRight: '48px' }} />
    <button type="button" onClick={() => setVisible(!visible)} aria-label={visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'} aria-pressed={visible} title={visible ? 'Masquer' : 'Afficher'} style={{ position: 'absolute', right: 12, top: '50%', transform: 'translateY(-50%)', border: 0, background: 'transparent', color: '#64748b', cursor: 'pointer', display: 'flex', padding: 4 }}>
      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>{visible && <path d="M3 3l18 18"/>}</svg>
    </button>
    </div>
    {isNewPassword && <small>8 caractères minimum, avec une majuscule, une minuscule et un caractère spécial (72 octets maximum).</small>}
  </div>;
}
