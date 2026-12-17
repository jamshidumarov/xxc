import { useCallback, useEffect, useState } from 'react'
import { certificateApi } from '../lib/api'
import { useLang } from '../i18n/useLang'
import Gallery from '../components/ui/Gallery'
import PageHeader from '../components/ui/PageHeader'
import Photo from '../components/ui/Photo'
import Sheet from '../components/ui/Sheet'
import { EmptyState, ErrorState } from '../components/ui/States'

/** [{ year, items }] — yangi yildan eskisiga. */
function groupByYear(items) {
  const years = new Map()
  for (const item of items) years.set(item.year ?? 0, [...(years.get(item.year ?? 0) ?? []), item])
  return [...years].sort(([a], [b]) => b - a).map(([year, list]) => ({ year, items: list }))
}

export default function Certificates() {
  const { t, field } = useLang()
  const c = t.certificates
  const [state, setState] = useState({ status: 'loading', items: [] })
  const [selected, setSelected] = useState(null)

  const load = useCallback(() => {
    certificateApi.getAll()
      .then((r) => setState({ status: 'ready', items: r.data }))
      .catch(() => setState({ status: 'error', items: [] }))
  }, [])

  useEffect(load, [load])

  const withImage = state.items.filter((item) => item.imageUrl)

  return (
    <>
      <PageHeader title={c.title} description={c.desc} />
      <section aria-busy={state.status === 'loading'} className="wrap pb-20 md:pb-28">
        {state.status === 'error' && <ErrorState onRetry={load} />}
        {state.status === 'loading' && <div aria-hidden="true" className="h-96 animate-pulse bg-sir-2" />}
        {state.status === 'ready' && state.items.length === 0 && <EmptyState icon="medal">{c.empty}</EmptyState>}

        {withImage.length > 0 && (
          <div className="mb-16">
            <h2 className="text-2xl font-semibold">{c.gallery}</h2>
            <ul className="mt-6 grid grid-cols-2 gap-4 md:grid-cols-3 lg:grid-cols-4">
              {withImage.map((item) => (
                <li key={item.id}>
                  <button type="button" onClick={() => setSelected(item)} className="block w-full text-left">
                    <Photo url={item.imageUrl} sizes="(min-width: 1024px) 24vw, 48vw" className="aspect-[3/4] w-full border border-line object-cover" />
                    <span className="mt-2 block font-medium">{field(item, 'title')}</span>
                  </button>
                </li>
              ))}
            </ul>
          </div>
        )}

        {state.items.length > 0 && (
          <>
            <ol className="border-t-2 border-lojuvard">
              {groupByYear(state.items).map(({ year, items }) => (
                <li key={year} className="grid gap-x-10 gap-y-2 border-b border-line py-7 md:grid-cols-[11rem_1fr] md:py-9">
                  <p className="font-heading text-4xl leading-none text-terrakota md:text-5xl">{year || '—'}</p>
                  <ul className="grid gap-6">
                    {items.map((item) => (
                      <li key={item.id} className="grid gap-x-8 lg:grid-cols-[1fr_9rem]">
                        <div>
                          <h2 className="text-lg leading-snug font-semibold md:text-xl">{field(item, 'title')}</h2>
                          {field(item, 'description') && <p className="mt-1 max-w-[64ch] text-ink-2">{field(item, 'description')}</p>}
                          {item.issuedBy && <p className="mt-1 text-ink-3">{item.issuedBy}</p>}
                        </div>
                        <p className={`font-medium max-lg:order-first lg:text-right ${item.type === 'AWARD' ? 'text-terrakota-deep' : 'text-feruza-deep'}`}>{c.types[item.type]}</p>
                      </li>
                    ))}
                  </ul>
                </li>
              ))}
            </ol>
            <p className="mt-6 text-ink-3">{c.source}</p>
          </>
        )}
      </section>

      {selected && (
        <Sheet label={field(selected, 'title')} onClose={() => setSelected(null)} className="md:h-[88vh] md:w-[min(92vw,900px)]">
          <Gallery images={[{ url: selected.imageUrl }]} alt={field(selected, 'title')} />
        </Sheet>
      )}
    </>
  )
}
