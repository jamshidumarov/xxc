import { useRef, useState } from 'react'
import { useLang } from '../../i18n/useLang'
import Icon from './Icon'
import Photo from './Photo'

/** Rasm galereyasi: mobil ekranda barmoq bilan suriladi, desktopda tugma, kichik rasm va ←/→ bilan. */
export default function Gallery({ images, alt }) {
  const { t } = useLang()
  const track = useRef(null)
  const [index, setIndex] = useState(0)
  const many = images.length > 1

  const goTo = (i) => {
    const el = track.current
    const next = Math.min(images.length - 1, Math.max(0, i))
    el?.scrollTo({ left: next * el.clientWidth })
  }

  const onKeyDown = (e) => {
    if (e.key === 'ArrowLeft') { e.preventDefault(); goTo(index - 1) }
    if (e.key === 'ArrowRight') { e.preventDefault(); goTo(index + 1) }
  }

  const arrow = 'absolute top-1/2 hidden size-12 -translate-y-1/2 items-center justify-center bg-white text-lojuvard transition-colors hover:bg-lojuvard hover:text-white disabled:opacity-30 disabled:hover:bg-white disabled:hover:text-lojuvard sm:flex'

  return (
    <div className="flex h-full flex-col bg-sir-2" onKeyDown={many ? onKeyDown : undefined}>
      <div className="relative min-h-0 flex-1">
        <div ref={track} tabIndex={many ? 0 : undefined} role={many ? 'group' : undefined} aria-label={many ? alt : undefined}
          onScroll={(e) => setIndex(Math.round(e.currentTarget.scrollLeft / e.currentTarget.clientWidth))}
          className="no-scrollbar flex h-[52svh] snap-x snap-mandatory overflow-x-auto scroll-smooth md:h-full">
          {images.length === 0 && <Photo alt={alt} className="h-full w-full" />}
          {images.map((img, i) => (
            <div key={img.id ?? img.url} className="h-full w-full shrink-0 snap-center p-3 md:p-6">
              <Photo url={img.url} alt={i === 0 ? alt : `${alt}, ${t.common.photo(i + 1, images.length)}`}
                sizes="(min-width: 768px) 58vw, 100vw" priority={i === 0} className="h-full w-full object-contain" />
            </div>
          ))}
        </div>

        {many && (
          <>
            <button type="button" onClick={() => goTo(index - 1)} disabled={index === 0} aria-label={t.common.prev} className={`${arrow} left-0`}>
              <Icon name="chevronLeft" size={24} />
            </button>
            <button type="button" onClick={() => goTo(index + 1)} disabled={index === images.length - 1} aria-label={t.common.next} className={`${arrow} right-0`}>
              <Icon name="chevronRight" size={24} />
            </button>
          </>
        )}
      </div>

      {many && (
        <div className="flex items-center justify-center gap-1 p-2">
          {images.map((img, i) => (
            <button key={img.id ?? img.url} type="button" onClick={() => goTo(i)}
              aria-label={t.common.photo(i + 1, images.length)} aria-current={i === index}
              className={`size-12 overflow-hidden border-2 transition-opacity md:size-14 ${i === index ? 'border-terrakota' : 'border-transparent opacity-60 hover:opacity-100'}`}>
              <Photo url={img.url} sizes="56px" className="h-full w-full object-cover" />
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
