import { Link } from 'react-router-dom'
import { useLang } from '../../i18n/useLang'
import { sortedImages } from '../../lib/images'
import Icon from '../ui/Icon'
import Photo from '../ui/Photo'

/** Portfolio ishi: rasm va ostida doim ko'rinib turadigan nom (hover talab qilinmaydi). */
export default function WorkCard({ item, to, ratio, frameClass = '', sizes, priority }) {
  const { t, field } = useLang()
  const images = sortedImages(item)
  const title = field(item, 'title')

  return (
    <article className="group relative">
      <div className={`relative overflow-hidden bg-sir-2 ${frameClass}`} style={{ aspectRatio: ratio }}>
        <Photo url={images[0]?.url} alt={title} sizes={sizes} priority={priority}
          className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-[1.03]" />
        {images.length > 1 && (
          <span className="absolute right-0 bottom-0 flex items-center gap-1.5 bg-white px-2.5 py-1 text-sm font-medium text-lojuvard">
            <Icon name="camera" size={16} /> <span className="sr-only">{t.common.photos(images.length)}</span>
            <span aria-hidden="true">{images.length}</span>
          </span>
        )}
      </div>
      <h3 className="mt-3 text-lg leading-snug font-semibold">
        <Link to={to} preventScrollReset={to.startsWith('?')} className="group-hover:text-terrakota-deep after:absolute after:inset-0">{title}</Link>
      </h3>
      <p className="mt-0.5 text-ink-3">{[t.categories[item.category] ?? item.category, item.year].filter(Boolean).join(', ')}</p>
    </article>
  )
}
