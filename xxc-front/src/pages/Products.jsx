import { Link, useSearchParams } from 'react-router-dom'
import { productApi } from '../lib/api'
import { telegramLink } from '../config/site'
import { formatPrice } from '../lib/format'
import { useCatalog } from '../hooks/useCatalog'
import { useSelectedItem } from '../hooks/useSelectedItem'
import { useLang } from '../i18n/useLang'
import Availability from '../components/catalog/Availability'
import ItemSheet from '../components/catalog/ItemSheet'
import ProductCard from '../components/catalog/ProductCard'
import CategoryFilter from '../components/ui/CategoryFilter'
import Icon from '../components/ui/Icon'
import PageHeader from '../components/ui/PageHeader'
import { EmptyState, ErrorState, LoadMore } from '../components/ui/States'

const GRID = 'grid grid-cols-2 gap-1 md:grid-cols-3 xl:grid-cols-4'

export default function Products() {
  const { t, field, spec } = useLang()
  const p = t.products
  const [searchParams, setSearchParams] = useSearchParams()
  const category = searchParams.get('category') || undefined
  const sort = searchParams.get('sort') in p.sorts ? searchParams.get('sort') : 'created_desc'
  const onlyAvailable = searchParams.get('available') === '1'

  const list = useCatalog(productApi.getAll, { category, sort, available: onlyAvailable ? 'AVAILABLE' : undefined })
  const { selected, close, hrefFor } = useSelectedItem(list.items, productApi.getById)
  const name = field(selected, 'name')
  const inStock = selected?.availability === 'AVAILABLE'

  const setParam = (key, value) => setSearchParams((prev) => {
    if (value) prev.set(key, value)
    else prev.delete(key)
    return prev
  }, { replace: true, preventScrollReset: true })

  return (
    <>
      <PageHeader title={p.title} description={p.desc} />

      <div className="sticky top-16 z-30 border-y border-line bg-sir md:top-20"><div className="wrap"><CategoryFilter /></div></div>

      <section aria-busy={list.loading} className="wrap py-8 md:py-10">
        <div className="mb-6 flex flex-wrap items-center justify-between gap-x-6 gap-y-3">
          <label className="flex min-h-11 cursor-pointer items-center gap-2.5 font-medium">
            <input type="checkbox" checked={onlyAvailable} onChange={(e) => setParam('available', e.target.checked && '1')}
              className="size-5 accent-lojuvard" />
            {p.onlyAvailable}
          </label>
          <label className="flex items-center gap-3">
            <span className="text-ink-2 max-sm:sr-only">{p.sort}</span>
            <select value={sort} onChange={(e) => setParam('sort', e.target.value !== 'created_desc' && e.target.value)} className="field w-auto">
              {Object.entries(p.sorts).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
          </label>
        </div>

        {list.error ? <ErrorState onRetry={list.retry} />
          : list.items.length === 0 ? (list.loading
            ? <div aria-hidden="true" className={`${GRID} animate-pulse`}>{Array.from({ length: 8 }, (_, i) => <div key={i} className="aspect-[3/4] bg-sir-2" />)}</div>
            : <EmptyState icon="package" action={<Link to="/products" className="btn btn-outline">{t.common.showAll}</Link>}>{p.empty}</EmptyState>)
          : (
            <div className={`${GRID} border border-line bg-line transition-opacity ${list.loading ? 'opacity-40' : ''}`}>
              {list.items.map((product) => <ProductCard key={product.id} product={product} to={hrefFor(product.id)} />)}
            </div>
          )}
        <LoadMore list={list} />
      </section>

      {selected && (
        <ItemSheet item={selected} title={name} description={field(selected, 'description')} onClose={close}
          highlight={
            <div className="mt-3 flex flex-wrap items-center gap-x-5 gap-y-1">
              <p className="text-2xl font-semibold text-lojuvard">
                {selected.price ? `${formatPrice(selected.price)} ${p.currency}` : p.noPrice}
              </p>
              <Availability value={selected.availability} />
            </div>
          }
          facts={[
            [p.specs.category, t.categories[selected.category]], [p.specs.dimensions, spec(selected.dimensions)],
            [p.specs.weight, spec(selected.weight)], [p.specs.material, spec(selected.material)],
          ]}
          actions={<>
            <Link to="/contact" state={{ about: name, type: inStock ? 'PURCHASE' : 'ORDER' }} className="btn btn-primary">{inStock ? p.buy : p.order}</Link>
            <a href={telegramLink(t.contact.about(name))} target="_blank" rel="noreferrer" className="btn btn-outline">
              <Icon name="telegram" size={20} /> {t.common.telegram}
            </a>
          </>} />
      )}
    </>
  )
}
