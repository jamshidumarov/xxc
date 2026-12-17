import { Link, useSearchParams } from 'react-router-dom'
import { portfolioApi } from '../lib/api'
import { telegramLink } from '../config/site'
import { imageRatio, sortedImages } from '../lib/images'
import { useCatalog } from '../hooks/useCatalog'
import { useColumnCount } from '../hooks/useColumnCount'
import { useSelectedItem } from '../hooks/useSelectedItem'
import { useLang } from '../i18n/useLang'
import ItemSheet from '../components/catalog/ItemSheet'
import WorkCard from '../components/catalog/WorkCard'
import CategoryFilter from '../components/ui/CategoryFilter'
import Icon from '../components/ui/Icon'
import PageHeader from '../components/ui/PageHeader'
import { EmptyState, ErrorState, LoadMore } from '../components/ui/States'

const CAPTION = 0.22 // karta ostidagi matnning taxminiy balandligi (ustun eniga nisbatan)
const ratioOf = (item) => Math.min(1.6, Math.max(0.72, imageRatio(sortedImages(item)[0]?.url)))

/** Ishlarni eng qisqa ustunga joylaydi: tartib chapdan o'ngga saqlanadi, rasmlar kesilmaydi. */
function toColumns(items, count) {
  const columns = Array.from({ length: count }, () => ({ height: 0, items: [] }))
  for (const item of items) {
    const target = columns.reduce((min, col) => (col.height < min.height - 0.01 ? col : min))
    target.items.push(item)
    target.height += 1 / ratioOf(item) + CAPTION
  }
  return columns
}

function Skeleton({ count }) {
  return (
    <div aria-hidden="true" className="grid animate-pulse gap-6 sm:grid-cols-2 lg:grid-cols-3">
      {Array.from({ length: count * 2 }, (_, i) => <div key={i} className="aspect-[4/5] bg-sir-2" />)}
    </div>
  )
}

export default function Portfolio() {
  const { t, field } = useLang()
  const [searchParams] = useSearchParams()
  const columnCount = useColumnCount()
  const category = searchParams.get('category') || undefined
  const list = useCatalog(portfolioApi.getAll, { category })
  const { selected, close, hrefFor } = useSelectedItem(list.items, portfolioApi.getById)
  const title = field(selected, 'title')

  return (
    <>
      <PageHeader title={t.portfolio.title} description={t.portfolio.desc} />

      <div className="sticky top-16 z-30 border-y border-line bg-sir md:top-20"><div className="wrap"><CategoryFilter /></div></div>

      <section aria-busy={list.loading} className="wrap py-10 md:py-14">
        {list.error ? <ErrorState onRetry={list.retry} />
          : list.items.length === 0 ? (list.loading
            ? <Skeleton count={columnCount} />
            : <EmptyState action={<Link to="/portfolio" className="btn btn-outline">{t.common.showAll}</Link>}>{t.portfolio.empty}</EmptyState>)
          : (
            <div className={`grid items-start gap-6 transition-opacity sm:grid-cols-2 lg:grid-cols-3 ${list.loading ? 'opacity-40' : ''}`}>
              {toColumns(list.items, columnCount).map((column, c) => (
                <div key={c} className="grid gap-10">
                  {column.items.map((item, i) => (
                    <WorkCard key={item.id} item={item} to={hrefFor(item.id)} ratio={ratioOf(item)} priority={i === 0}
                      sizes="(min-width: 1024px) 30vw, (min-width: 640px) 46vw, 92vw" />
                  ))}
                </div>
              ))}
            </div>
          )}
        <LoadMore list={list} />
      </section>

      {selected && (
        <ItemSheet item={selected} title={title} description={field(selected, 'description')} onClose={close}
          facts={[[t.portfolio.category, t.categories[selected.category]], [t.portfolio.year, selected.year]]}
          actions={<>
            <Link to="/contact" state={{ about: title, type: 'ORDER' }} className="btn btn-primary">{t.portfolio.orderSimilar}</Link>
            <a href={telegramLink(t.contact.about(title))} target="_blank" rel="noreferrer" className="btn btn-outline">
              <Icon name="telegram" size={20} /> {t.common.telegram}
            </a>
          </>} />
      )}
    </>
  )
}
