import { useState } from 'react'
import { imageSource } from '../../lib/images'
import Icon from './Icon'

/** Moslashuvchan (srcset) rasm. Rasm bo'lmasa yoki yuklanmasa — belgi ko'rsatadi. */
export default function Photo({ url, alt = '', sizes = '100vw', className = '', priority = false, ...rest }) {
  const [failedUrl, setFailedUrl] = useState(null)

  if (!url || failedUrl === url) {
    return (
      <span role={alt ? 'img' : undefined} aria-label={alt || undefined}
        className={`flex items-center justify-center bg-sir-2 text-ink-3 ${className}`}>
        <Icon name="vase" size={48} strokeWidth={1.25} />
      </span>
    )
  }

  return (
    <img
      {...imageSource(url)}
      sizes={sizes}
      alt={alt}
      loading={priority ? 'eager' : 'lazy'}
      fetchPriority={priority ? 'high' : undefined}
      decoding={priority ? 'sync' : 'async'}
      onError={() => setFailedUrl(url)}
      className={className}
      {...rest}
    />
  )
}
