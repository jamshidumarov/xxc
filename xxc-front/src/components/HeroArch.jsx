import { useEffect, useState } from 'react'
import archFrame from '../assets/arch-frame.webp'
import { useLang } from '../i18n/useLang'
import Photo from './ui/Photo'

const INTERVAL = 5500

/**
 * Bosh sahifa portali: Dombirobod masjididan olingan haqiqiy koshin ravoq,
 * ichida ustalarning ishlari almashadi. Arka surati shaffof fonli, ichki rasm uning ortida turadi.
 */
export default function HeroArch({ slides }) {
  const { t } = useLang()
  const [index, setIndex] = useState(0)
  const [auto, setAuto] = useState(() => !window.matchMedia('(prefers-reduced-motion: reduce)').matches)
  const [hovered, setHovered] = useState(false)

  useEffect(() => {
    if (!auto || hovered) return
    const timer = setInterval(() => setIndex((i) => (i + 1) % slides.length), INTERVAL)
    return () => clearInterval(timer)
  }, [auto, hovered, slides.length])

  return (
    <figure className="relative mx-auto w-full" onMouseEnter={() => setHovered(true)} onMouseLeave={() => setHovered(false)}>
      <div className="relative aspect-[968/1048]">
        <div className="absolute inset-0" style={{ clipPath: 'url(#ravoq)' }}>
          {slides.map((slide, i) => (
            <Photo key={slide.image} url={`/resources/${slide.image}.jpg`} alt={i === index ? slide.label : ''} aria-hidden={i !== index}
              priority={i === 0} fetchPriority={i === 0 ? 'high' : 'low'} sizes="(min-width: 1024px) 560px, 92vw"
              className={`absolute inset-0 h-full w-full object-cover transition-opacity duration-1000 ${i === index ? 'opacity-100' : 'opacity-0'}`} />
          ))}
        </div>
        <img src={archFrame} alt="" width="968" height="1048" fetchPriority="high" className="pointer-events-none absolute inset-0 h-full w-full" />
        <svg width="0" height="0" aria-hidden="true" className="absolute">
          <clipPath id="ravoq" clipPathUnits="objectBoundingBox">
            <path d="M0.0558 1.0000 L0.0561 0.9517 L0.0563 0.8512 L0.0561 0.7431 L0.0558 0.6450 L0.0554 0.5433 L0.0551 0.4723 L0.0553 0.4254 L0.0582 0.3866 L0.0641 0.3500 L0.0736 0.3184 L0.0868 0.2904 L0.1044 0.2647 L0.1258 0.2406 L0.1516 0.2176 L0.1812 0.1965 L0.2152 0.1757 L0.2523 0.1546 L0.2888 0.1355 L0.3291 0.1159 L0.3673 0.0981 L0.4078 0.0798 L0.4371 0.0669 L0.4614 0.0566 L0.4796 0.0498 L0.4928 0.0453 L0.5057 0.0496 L0.5261 0.0569 L0.5523 0.0678 L0.5837 0.0811 L0.6205 0.0967 L0.6600 0.1140 L0.6994 0.1325 L0.7376 0.1516 L0.7739 0.1719 L0.8076 0.1929 L0.8364 0.2138 L0.8610 0.2355 L0.8819 0.2589 L0.8998 0.2835 L0.9142 0.3095 L0.9249 0.3372 L0.9325 0.3663 L0.9370 0.3922 L0.9395 0.4278 L0.9411 0.4902 L0.9421 0.5691 L0.9436 0.6565 L0.9452 0.7587 L0.9475 0.9015 L0.9494 1.0000Z" />
          </clipPath>
        </svg>
      </div>

      <figcaption className="absolute inset-x-[11.5%] bottom-0 bg-white/94 px-4 pt-3 pb-1">
        <p className="min-h-[2lh] text-sm leading-snug font-medium md:text-base">{slides[index].label}</p>
        <div role="group" aria-label={t.home.slideLabel} className="flex gap-2">
          {slides.map((slide, i) => (
            <button key={slide.image} type="button" aria-label={slide.label} aria-current={i === index}
              onClick={() => { setIndex(i); setAuto(false) }} className="group flex h-8 flex-1 items-center">
              <span className={`h-1 w-full transition-colors ${i === index ? 'bg-terrakota' : 'bg-line group-hover:bg-feruza'}`} />
            </button>
          ))}
        </div>
      </figcaption>
    </figure>
  )
}
