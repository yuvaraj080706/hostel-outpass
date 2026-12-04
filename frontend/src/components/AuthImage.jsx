import { useEffect, useState } from 'react';
import { fetchBlobUrl } from '../api.js';

/** Shows a photo stored in PostgreSQL. Falls back to the person's initial when there is no photo. */
export default function AuthImage({ fileId, name = '', className = '' }) {
  const [src, setSrc] = useState(null);

  useEffect(() => {
    let active = true;
    let objectUrl = null;
    setSrc(null);
    if (fileId) {
      fetchBlobUrl(fileId)
        .then((url) => {
          objectUrl = url;
          if (active) setSrc(url);
        })
        .catch(() => {});
    }
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [fileId]);

  if (!src) {
    return (
      <div className={`photo photo-empty ${className}`} role="img" aria-label={name ? `No photo for ${name}` : 'No photo'}>
        {name.trim().charAt(0).toUpperCase()}
      </div>
    );
  }
  return <img className={`photo ${className}`} src={src} alt={name} />;
}
