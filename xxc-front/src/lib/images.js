import resources from './resource-images.json'

const RESOURCE = /^\/resources\/([\w-]+)\.jpg$/
// Nomida o'lchami bor: backend MediaStorage.java yaratadi
const MEDIA = /^(\/media\/.+-(\d+)x(\d+))\.jpg$/
const MEDIA_WIDTHS = [480, 960]

/**
 * Rasm URL'idan <img> uchun src/srcSet va (ma'lum bo'lsa) o'lchamlarni qaytaradi.
 * - /resources/*.jpg  → `npm run images` yaratgan WebP nusxalar
 * - /media/*.jpg      → bot orqali yuklangan, backend kichraytirgan nusxalar
 * - boshqa manzillar  → o'zgarishsiz
 */
export function imageSource(url) {
  const local = url?.match(RESOURCE)
  const meta = local && resources[local[1]]
  if (meta) {
    return {
      src: url,
      srcSet: meta.widths.map((w) => `/resources/webp/${local[1]}-${w}.webp ${w}w`).join(', '),
      width: meta.width,
      height: meta.height,
    }
  }

  const media = url?.match(MEDIA)
  if (media) {
    const [, base, w, h] = media
    const width = Number(w)
    const small = MEDIA_WIDTHS.filter((s) => s < width).map((s) => `${base}-w${s}.jpg ${s}w`)
    return { src: url, srcSet: [...small, `${url} ${width}w`].join(', '), width, height: Number(h) }
  }

  return { src: url }
}

/** Eni/bo'yi nisbati; noma'lum bo'lsa kvadratga yaqin qiymat. */
export function imageRatio(url, fallback = 0.9) {
  const { width, height } = imageSource(url)
  return width ? width / height : fallback
}

/** Asosiy rasm birinchi turadigan ro'yxat. */
export function sortedImages(item) {
  return [...(item?.images ?? [])].sort((a, b) =>
    Number(Boolean(b.isPrimary)) - Number(Boolean(a.isPrimary)) || (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
}
