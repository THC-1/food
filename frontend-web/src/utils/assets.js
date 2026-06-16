const ASSET_BASE_URL = import.meta.env?.VITE_ASSET_BASE_URL || ''
const FALLBACK_IMAGE = '/favicon.ico'

export function assetUrl(path, fallback = FALLBACK_IMAGE) {
  if (!path || typeof path !== 'string') {
    return fallback
  }
  if (/^(https?:)?\/\//.test(path) || path.startsWith('data:')) {
    return path
  }
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  return `${ASSET_BASE_URL}${normalizedPath}`
}
