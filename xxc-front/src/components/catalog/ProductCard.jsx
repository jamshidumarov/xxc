import { Link } from 'react-router-dom'
import { useLang } from '../../i18n/useLang'
import { formatPrice } from '../../lib/format'
import { sortedImages } from '../../lib/images'
import Photo from '../ui/Photo'
import Availability from './Availability'

export default function ProductCard({ product, to }) {
  const { t, field, spec } = useLang()
  const name = field(product, 'name')

  return (
    <article className="group relative flex flex-col bg-white">
      <div className="aspect-square overflow-hidden bg-sir-2">
        <Photo url={sortedImages(product)[0]?.url} alt={name} sizes="(min-width: 1280px) 310px, (min-width: 768px) 32vw, 48vw"
          className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-[1.03]" />
      </div>
      <div className="flex flex-1 flex-col p-3 sm:p-4">
        <h2 className="leading-snug font-semibold sm:text-lg">
          <Link to={to} preventScrollReset className="group-hover:text-terrakota-deep after:absolute after:inset-0">{name}</Link>
        </h2>
        {product.dimensions && <p className="mt-1 text-sm text-ink-3">{spec(product.dimensions)}</p>}
        <div className="mt-auto pt-3">
          <p className="font-semibold text-lojuvard sm:text-xl">
            {product.price ? `${formatPrice(product.price)} ${t.products.currency}` : t.products.noPrice}
          </p>
          <Availability value={product.availability} className="mt-1 text-sm" />
        </div>
      </div>
    </article>
  )
}
