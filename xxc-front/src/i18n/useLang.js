import { createContext, useContext } from 'react'

export const LanguageContext = createContext(null)

/** { lang, t, changeLang, field } — t: joriy tildagi matnlar, field: API obyektidan mos til maydoni. */
export const useLang = () => useContext(LanguageContext)
