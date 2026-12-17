// Ko'rinmas "word joiner": defisdan keyin satr bo'linmaydi
const JOINER = '\u2060'

/** "1-o'rin", "2016-yil", "1-е место" satr oxirida bo'linib qolmasin. */
export const keepOrdinals = (text) => text.replace(/(\d-)(?=\p{L})/gu, `$1${JOINER}`)

/** O'zbekcha matndagi oddiy ' belgisini to'g'risiga almashtiradi: o' → o‘, g' → g‘, san'at → san’at. */
export const typographUz = (text) =>
  keepOrdinals(text).replace(/([oOgG])'/g, '$1‘').replace(/'/g, '’')

/** Tarjima obyektining barcha matnlariga qo'llaydi (funksiyalar natijasiga ham). */
export function mapStrings(value, fn) {
  if (typeof value === 'string') return fn(value)
  if (typeof value === 'function') return (...args) => fn(value(...args))
  if (Array.isArray(value)) return value.map((v) => mapStrings(v, fn))
  if (value && typeof value === 'object') {
    return Object.fromEntries(Object.entries(value).map(([k, v]) => [k, mapStrings(v, fn)]))
  }
  return value
}
