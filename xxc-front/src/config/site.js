// Aloqa ma'lumotlarining yagona manbai. Shu yerda o'zgartirilsa, butun saytda yangilanadi.
export const TELEGRAM = { label: '@xxceramics', href: 'https://t.me/xxceramics' }
export const INSTAGRAM = { label: '@xx_ceramics', href: 'https://instagram.com/xx_ceramics' }

// Haqiqiy raqam berilmaguncha null: saytda telefon umuman ko'rsatilmaydi.
// Misol: { label: '+998 90 000 00 00', href: 'tel:+998900000000' }
export const PHONE = null

/** Telegram havolasi, kerak bo'lsa tayyor xabar matni bilan. */
export const telegramLink = (text) =>
  text ? `${TELEGRAM.href}?text=${encodeURIComponent(text)}` : TELEGRAM.href

/** Mahsulot va portfolio kategoriyalari — backend'dagi Category enum bilan bir xil. */
export const CATEGORIES = ['KERAMIKA', 'LEPKA', 'TYAGA', 'KULOLCHILIK', 'SUVENIR', 'BUYURTMA']
