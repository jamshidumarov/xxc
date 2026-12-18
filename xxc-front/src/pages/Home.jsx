import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { certificateApi, portfolioApi } from '../lib/api'
import { INSTAGRAM, PHONES, TELEGRAM, botLink } from '../config/site'
import { useLang } from '../i18n/useLang'
import HeroArch from '../components/HeroArch'
import WorkCard from '../components/catalog/WorkCard'
import Icon from '../components/ui/Icon'
import Photo from '../components/ui/Photo'

// Har bir yo'nalish uchun ustalarning o'z ishidan surat. KERAMIKA — asosiy yo'nalish, katta katak.
const DIRECTIONS = [
  { category: 'KERAMIKA', image: 'mosque-corridor-1' },
  { category: 'LEPKA', image: 'ceiling-medallion' },
  { category: 'TYAGA', image: 'ceiling-install' },
  { category: 'KULOLCHILIK', image: 'plate-ninth-century' },
  { category: 'SUVENIR', image: 'peacock-1' },
]

export default function Home() {
  const { t, field } = useLang()
  const h = t.home
  const [featured, setFeatured] = useState([])
  const [awards, setAwards] = useState([])

  useEffect(() => {
    portfolioApi.getFeatured().then((r) => setFeatured(r.data.slice(0, 4))).catch(() => {})
    certificateApi.getAll({ type: 'AWARD' }).then((r) => setAwards(r.data.slice(0, 4))).catch(() => {})
  }, [])

  return (
    <>
      <section className="wrap grid items-end gap-x-12 gap-y-10 pt-24 md:pt-28 lg:min-h-[calc(min(100svh,920px)-84px)] lg:grid-cols-2">
        <div className="lg:self-center lg:pb-20">
          <h1 className="font-heading text-display text-lojuvard">{h.title}</h1>
          <p className="mt-6 max-w-[46ch] text-lg text-ink-2 md:text-xl">{h.lead}</p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link to="/contact" className="btn btn-primary">{h.order}</Link>
            <Link to="/portfolio" className="btn btn-outline">{h.works}</Link>
          </div>
        </div>
        <div className="mx-auto w-full max-w-[460px] lg:max-w-[min(620px,calc((100svh-196px)*0.92))]">
          <HeroArch slides={h.slides} />
        </div>
      </section>
      <div className="izora" aria-hidden="true" />

      <section className="wrap py-20 md:py-28">
        <h2 className="font-heading text-title text-lojuvard">{h.directionsTitle}</h2>
        <ul className="mt-10 grid grid-cols-2 gap-1 lg:grid-cols-4">
          {DIRECTIONS.map(({ category, image }, i) => (
            <li key={category} className={i === 0 ? 'col-span-2 lg:row-span-2' : ''}>
              <Link to={`/portfolio?category=${category}`}
                className={`group relative block h-full overflow-hidden bg-lojuvard-deep ${i === 0 ? 'aspect-[4/3] lg:aspect-auto' : 'aspect-[4/5] sm:aspect-square'}`}>
                <Photo url={`/resources/${image}.jpg`} sizes={i === 0 ? '(min-width: 1024px) 50vw, 100vw' : '(min-width: 1024px) 25vw, 50vw'}
                  className="absolute inset-0 h-full w-full object-cover transition-transform duration-500 group-hover:scale-[1.03]" />
                <span className="absolute inset-x-0 bottom-0 bg-linear-to-t from-lojuvard-deep via-lojuvard-deep/85 to-transparent p-4 pt-16 text-white sm:p-5 sm:pt-20">
                  <span className={`block font-heading leading-tight ${i === 0 ? 'text-4xl md:text-5xl' : 'text-2xl md:text-3xl'}`}>{t.categories[category]}</span>
                  <span className={`mt-1 text-white/90 max-sm:text-sm ${i === 0 ? 'block max-w-[44ch] md:text-lg' : 'block max-w-[30ch]'}`}>{h.directions[category]}</span>
                </span>
              </Link>
            </li>
          ))}
        </ul>
      </section>

      {featured.length > 0 && (
        <section className="bg-sir-2 py-20 md:py-28">
          <div className="wrap">
            <div className="flex flex-wrap items-end justify-between gap-x-8 gap-y-4">
              <h2 className="font-heading text-title text-lojuvard">{h.worksTitle}</h2>
              <Link to="/portfolio" className="link">{h.allWorks} <Icon name="arrowRight" size={18} /></Link>
            </div>
            <div className="mt-10 grid gap-x-6 gap-y-10 lg:grid-cols-12">
              {featured.map((item, i) => (
                <div key={item.id} className={i % 3 === 0 ? 'lg:col-span-7' : 'lg:col-span-5'}>
                  <WorkCard item={item} to={`/portfolio?item=${item.id}`} frameClass="aspect-[4/3] lg:aspect-auto lg:h-[500px]"
                    sizes="(min-width: 1024px) 58vw, 92vw" />
                </div>
              ))}
            </div>
          </div>
        </section>
      )}

      <section className="bg-lojuvard text-white">
        <div className="grid lg:grid-cols-2">
          <div className="relative">
            <Photo url="/resources/founders.jpg" alt={h.foundersAlt} sizes="(min-width: 1024px) 50vw, 100vw" className="h-full max-h-[640px] w-full object-cover object-top lg:absolute lg:inset-0 lg:max-h-none" />
          </div>
          <div className="px-5 py-14 md:px-12 md:py-20 lg:max-w-[680px] lg:px-16">
            <h2 className="font-heading text-title">{h.masterTitle}</h2>
            <p className="mt-5 text-lg text-white/85">{h.masterText}</p>
            {awards.length > 0 && (
              <ol className="mt-8 border-t border-white/20">
                {awards.map((award) => (
                  <li key={award.id} className="grid grid-cols-[4.5rem_1fr] items-baseline gap-4 border-b border-white/20 py-4">
                    <span className="font-heading text-2xl text-feruza-light">{award.year}</span>
                    <span>{field(award, 'title')}</span>
                  </li>
                ))}
              </ol>
            )}
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/about" className="btn btn-on-dark">{h.masterAbout}</Link>
              <Link to="/certificates" className="btn btn-on-dark">{h.masterAll}</Link>
            </div>
          </div>
        </div>
      </section>

      <section className="wrap grid gap-x-16 gap-y-10 py-20 md:py-28 lg:grid-cols-[1fr_1.5fr]">
        <div>
          <h2 className="font-heading text-title text-lojuvard">{h.orderTitle}</h2>
          <div className="mt-8 flex flex-col items-start gap-3 max-sm:items-stretch">
            <Link to="/contact" className="btn btn-primary">{h.order}</Link>
            <a href={botLink()} target="_blank" rel="noreferrer" className="btn btn-outline">
              <Icon name="telegram" size={20} /> {t.common.telegram}
            </a>
          </div>
          <dl className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-1">
            <div>
              <dt className="font-semibold text-lojuvard">{h.call}</dt>
              {PHONES.map(({ label, href }) => (
                <dd key={href}>
                  <a href={href} className="inline-flex items-center gap-2.5 py-1.5 text-lg hover:text-lojuvard hover:underline">
                    <Icon name="phone" size={20} className="text-feruza-deep" /> {label}
                  </a>
                </dd>
              ))}
            </div>
            <div>
              <dt className="font-semibold text-lojuvard">{h.follow}</dt>
              {[['telegram', TELEGRAM, t.contact.telegram], ['instagram', INSTAGRAM, t.contact.instagram]].map(([icon, { label, href }, name]) => (
                <dd key={href}>
                  <a href={href} target="_blank" rel="noreferrer" className="inline-flex items-center gap-2.5 py-1.5 text-lg hover:text-lojuvard hover:underline">
                    <Icon name={icon} size={20} className="text-feruza-deep" /> <span><span className="sr-only">{name}: </span>{label}</span>
                  </a>
                </dd>
              ))}
            </div>
          </dl>
        </div>
        <ol className="border-t border-line">
          {h.orderSteps.map((step, i) => (
            <li key={step.title} className="grid grid-cols-[3rem_1fr] gap-x-4 border-b border-line py-6 sm:grid-cols-[3rem_10rem_1fr]">
              <span aria-hidden="true" className="font-heading text-3xl leading-none text-terrakota">{i + 1}</span>
              <h3 className="text-lg font-semibold">{step.title}</h3>
              <p className="text-ink-2 max-sm:col-start-2">{step.text}</p>
            </li>
          ))}
        </ol>
      </section>
    </>
  )
}
