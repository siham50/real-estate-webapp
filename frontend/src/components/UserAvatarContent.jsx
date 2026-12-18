import React, { useState } from 'react';
import { getImageUrl } from '../utils/imageUtils';

export default function UserAvatarContent({ user, name, fallback }) {
  const [failedUrl, setFailedUrl] = useState(null);
  const url = user?.profileImageUrl ? getImageUrl(user.profileImageUrl) : null;
  const displayName = name || `${user?.firstName || ''} ${user?.lastName || ''}`.trim();
  if (url && failedUrl !== url) return <img className="user-avatar-image" src={url} alt="" onError={() => setFailedUrl(url)} />;
  return <>{displayName?.trim().charAt(0).toUpperCase() || fallback || '?'}</>;
}
