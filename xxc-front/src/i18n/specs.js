// O'lcham, og'irlik va material bazada bitta tilda (o'zbekcha) saqlanadi.
// Bu yerda ko'p uchraydigan so'zlar tarjima qilinadi; lug'atda yo'q qism o'zicha chiqadi.
const TERMS = {
  ru: {
    sm: 'см', mm: 'мм', m: 'м', g: 'г', kg: 'кг',
    'shamot loy': 'шамот', 'qizil loy': 'красная глина', sopol: 'керамика', 'sopol koshin': 'керамический изразец',
    koshin: 'изразец', gips: 'гипс', terrakota: 'терракота', 'rangli sir': 'цветная глазурь', 'feruza sir': 'бирюзовая глазурь',
  },
  en: {
    sm: 'cm',
    'shamot loy': 'fireclay', 'qizil loy': 'red clay', sopol: 'ceramic', 'sopol koshin': 'ceramic tile',
    koshin: 'tile', gips: 'gypsum plaster', terrakota: 'terracotta', 'rangli sir': 'coloured glaze', 'feruza sir': 'turquoise glaze',
  },
}

const capitalize = (text) => text.charAt(0).toUpperCase() + text.slice(1)

/** "40×60 sm" → "40×60 см", "Shamot loy, rangli sir" → "Шамот, цветная глазурь" */
export function translateSpec(value, lang) {
  const terms = TERMS[lang]
  if (!value || !terms) return value
  const parts = value.split(/,\s*/).map((part) =>
    terms[part.trim().toLowerCase()]
      ?? part.replace(/(\d\s*)(sm|mm|m|kg|g)(?!\p{L})/giu, (_, number, unit) => number + (terms[unit.toLowerCase()] ?? unit)))
  return capitalize(parts.join(', '))
}
