import { useCallback, useEffect, useMemo, useState } from 'react'
import { LanguageContext } from './useLang'
import { keepOrdinals, mapStrings, typographUz } from './typography'
import { translateSpec } from './specs'
import uz from './uz'
import ru from './ru'
import en from './en'

const translations = { uz: mapStrings(uz, typographUz), ru: mapStrings(ru, keepOrdinals), en }
const SUFFIX = { uz: 'Uz', ru: 'Ru', en: 'En' }

export default function LanguageProvider({ children }) {
  const [lang, setLang] = useState(() => {
    const saved = localStorage.getItem('xxc_lang')
    return translations[saved] ? saved : 'uz'
  })
  const t = translations[lang]

  useEffect(() => {
    document.documentElement.lang = lang
    document.querySelector('meta[name="description"]')?.setAttribute('content', t.meta.description)
  }, [lang, t])

  const changeLang = useCallback((next) => {
    setLang(next)
    localStorage.setItem('xxc_lang', next)
  }, [])

  // field(item, 'name') → item.nameUz | nameRu | nameEn; tarjima bo'lmasa o'zbekchasi
  const field = useCallback((obj, name) => {
    const translated = obj?.[name + SUFFIX[lang]]
    if (translated && lang !== 'uz') return keepOrdinals(translated)
    return typographUz(obj?.[`${name}Uz`] ?? '')
  }, [lang])

  const spec = useCallback((text) => translateSpec(text, lang), [lang])

  const value = useMemo(() => ({ lang, t, changeLang, field, spec }), [lang, t, changeLang, field, spec])

  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>
}
