// Aloqa ma'lumotlarining yagona manbai. Shu yerda o'zgartirilsa, butun saytda yangilanadi.
// Telegram kanal (yangiliklar) va bot (murojaat) — boshqa-boshqa narsa
export const TELEGRAM = { label: '@xxceramics', href: 'https://t.me/xxceramics' }
export const INSTAGRAM = { label: '@xx_ceramics', href: 'https://instagram.com/xx_ceramics' }

export const PHONES = [
  { label: '+998 94 611 76 06', href: 'tel:+998946117606' },
  { label: '+998 94 174 76 62', href: 'tel:+998941747662' },
]

// Murojaat boti (xxc-back CustomerBot). Bot mijozdan ism, raqam va nima kerakligini so'raydi.
const BOT = 'https://t.me/xxc_admin_bot'

/** Botga havola. `topic`: mahsulot `p_<id>` yoki ish `w_<id>`, bot uni murojaat mavzusiga yozadi. */
export const botLink = (topic) => (topic ? `${BOT}?start=${topic}` : BOT)

/** Mahsulot va portfolio kategoriyalari — backend'dagi Category enum bilan bir xil. */
export const CATEGORIES = ['KERAMIKA', 'LEPKA', 'TYAGA', 'KULOLCHILIK', 'SUVENIR', 'BUYURTMA']
