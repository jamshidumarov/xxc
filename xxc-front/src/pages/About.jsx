import { Link } from 'react-router-dom'
import { useLang } from '../i18n/useLang'
import Photo from '../components/ui/Photo'

export default function About() {
  const { t } = useLang()
  const a = t.about

  return (
    <>
      <section className="wrap grid items-start gap-x-16 gap-y-10 pt-28 pb-20 md:pt-36 md:pb-28 lg:grid-cols-[1.3fr_1fr]">
        <div>
          <h1 className="font-heading text-title text-lojuvard">{a.title}</h1>
          <p className="mt-5 max-w-[40ch] text-xl text-ink md:text-2xl">{a.lead}</p>
          <div className="mt-8 max-w-[62ch] space-y-5 text-lg text-ink-2">
            {a.story.map((paragraph) => <p key={paragraph}>{paragraph}</p>)}
          </div>
        </div>
        <Photo url="/resources/master-portrait.jpg" alt={a.portraitAlt} priority sizes="(min-width: 1024px) 420px, 92vw"
          className="w-full max-w-[420px] lg:justify-self-end" />
      </section>

      <Photo url="/resources/founders.jpg" alt={t.home.foundersAlt} className="max-h-[640px] w-full object-cover object-[50%_30%]" />
      <div className="izora" aria-hidden="true" />

      <section className="wrap py-20 md:py-28">
        <h2 className="max-w-[18ch] font-heading text-title text-lojuvard">{a.journeyTitle}</h2>
        <p className="mt-4 max-w-[58ch] text-lg text-ink-2">{a.journeyText}</p>
        <ol className="mt-10 grid gap-6 md:grid-cols-3 md:gap-1">
          {a.journey.map(({ image, label }) => (
            <li key={image}>
              <Photo url={`/resources/${image}.jpg`} alt={label} sizes="(min-width: 768px) 31vw, 92vw" className="aspect-square w-full object-cover" />
              <p className="mt-3 max-w-[32ch] font-medium">{label}</p>
            </li>
          ))}
        </ol>
      </section>

      <section className="bg-sir-2 py-20 md:py-28">
        <div className="wrap grid gap-x-16 gap-y-8 lg:grid-cols-[1fr_1.7fr]">
          <h2 className="font-heading text-title text-lojuvard">{a.materialsTitle}</h2>
          <dl className="border-t border-[#C3CBD9]">
            {a.materials.map(({ term, text }) => (
              <div key={term} className="grid gap-x-8 gap-y-1 border-b border-[#C3CBD9] py-5 sm:grid-cols-[11rem_1fr]">
                <dt className="text-lg font-semibold">{term}</dt>
                <dd className="text-ink-2">{text}</dd>
              </div>
            ))}
          </dl>
        </div>
      </section>

      <section className="bg-lojuvard text-white">
        <div className="wrap flex flex-wrap items-center justify-between gap-x-12 gap-y-6 py-16 md:py-20">
          <div>
            <h2 className="font-heading text-title">{a.ctaTitle}</h2>
            <p className="mt-3 max-w-[48ch] text-lg text-white/85">{a.ctaText}</p>
          </div>
          <Link to="/contact" className="btn btn-primary">{t.home.order}</Link>
        </div>
      </section>
    </>
  )
}
