import { useSearchParams } from 'react-router-dom'
import { CATEGORIES } from '../../config/site'
import { useLang } from '../../i18n/useLang'

/** Yo'nalish filtri. Tanlov URL'da (?category=LEPKA), mobil ekranda gorizontal suriladi. */
export default function CategoryFilter() {
  const { t } = useLang()
  const [searchParams, setSearchParams] = useSearchParams()
  const active = searchParams.get('category') ?? ''

  const select = (category) => setSearchParams((prev) => {
    if (category) prev.set('category', category)
    else prev.delete('category')
    prev.delete('item')
    return prev
  }, { preventScrollReset: true })

  return (
    <div role="group" aria-label={t.common.filter}
      className="no-scrollbar -mx-5 flex gap-x-6 overflow-x-auto px-5 md:mx-0 md:flex-wrap md:px-0">
      {['', ...CATEGORIES].map((category) => {
        const selected = active === category
        return (
          <button key={category} type="button" onClick={() => select(category)} aria-pressed={selected}
            className={`min-h-12 shrink-0 border-b-[3px] whitespace-nowrap transition-colors ${selected
              ? 'border-terrakota font-semibold text-lojuvard'
              : 'border-transparent text-ink-2 hover:border-feruza hover:text-lojuvard'}`}>
            {t.categories[category]}
          </button>
        )
      })}
    </div>
  )
}
