import { useEffect, useState } from 'react'
import { Link, NavLink, useLocation } from 'react-router-dom'
import logo from '../../assets/logo.webp'
import { telegramLink } from '../../config/site'
import { useLang } from '../../i18n/useLang'
import Icon from '../ui/Icon'

const LANGS = ['uz', 'ru', 'en']

function LangSwitch({ className = '' }) {
  const { lang, t, changeLang } = useLang()
  return (
    <div role="group" aria-label={t.nav.language} className={`flex ${className}`}>
      {LANGS.map((l) => (
        <button key={l} type="button" onClick={() => changeLang(l)} aria-pressed={lang === l} lang={l}
          className={`min-h-11 min-w-10 text-sm font-semibold uppercase transition-colors ${lang === l
            ? 'text-terrakota-deep' : 'text-ink-3 hover:text-lojuvard'}`}>
          {l}
        </button>
      ))}
    </div>
  )
}

export default function Navbar() {
  const { pathname } = useLocation()
  const { t } = useLang()
  // Menyu qaysi sahifada ochilganini eslaydi: boshqa sahifaga o'tilsa o'zi yopiladi
  const [openOn, setOpenOn] = useState(null)
  const open = openOn === pathname
  const [scrolled, setScrolled] = useState(() => window.scrollY > 8)

  const links = [
    { to: '/portfolio', label: t.nav.portfolio },
    { to: '/products', label: t.nav.products },
    { to: '/about', label: t.nav.about },
    { to: '/certificates', label: t.nav.certificates },
  ]

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  useEffect(() => {
    if (!open) return
    const onKey = (e) => { if (e.key === 'Escape') setOpenOn(null) }
    document.body.style.overflow = 'hidden'
    window.addEventListener('keydown', onKey)
    return () => {
      document.body.style.overflow = ''
      window.removeEventListener('keydown', onKey)
    }
  }, [open])

  return (
    <>
      <a href="#main" className="btn btn-primary fixed top-2 left-2 z-[60] -translate-y-20 focus:translate-y-0">{t.nav.skip}</a>

      <header className={`fixed inset-x-0 top-0 z-50 border-b bg-sir transition-colors ${scrolled || open ? 'border-line' : 'border-transparent'}`}>
        <div className="wrap flex h-16 items-center justify-between gap-6 md:h-20">
          <Link to="/" aria-label={`X&X Ceramics — ${t.nav.home}`} className="flex items-center gap-3">
            <img src={logo} alt="" width="306" height="188" className="h-11 w-auto md:h-13" />
            <span className="font-heading text-xl text-lojuvard md:text-2xl">Ceramics</span>
          </Link>

          <nav aria-label={t.nav.main} className="hidden items-center gap-8 lg:flex">
            {links.map(({ to, label }) => (
              <NavLink key={to} to={to}
                className={({ isActive }) => `border-b-[3px] py-2 font-medium transition-colors ${isActive
                  ? 'border-terrakota text-lojuvard' : 'border-transparent text-ink-2 hover:text-lojuvard'}`}>
                {label}
              </NavLink>
            ))}
          </nav>

          <div className="flex items-center gap-2 md:gap-4">
            <LangSwitch className="max-sm:hidden" />
            <Link to="/contact" className="btn btn-primary max-lg:hidden">{t.nav.contact}</Link>
            <button type="button" onClick={() => setOpenOn(open ? null : pathname)}
              aria-label={open ? t.nav.menuClose : t.nav.menuOpen} aria-expanded={open} aria-controls="mobile-menu"
              className="-mr-2.5 flex size-12 items-center justify-center text-lojuvard lg:hidden">
              <Icon name={open ? 'close' : 'menu'} size={28} strokeWidth={2} />
            </button>
          </div>
        </div>
      </header>

      {open && (
        <div id="mobile-menu" className="animate-[fade-in_0.16s_ease-out] fixed inset-x-0 top-16 bottom-0 z-40 overflow-y-auto bg-sir md:top-20 lg:hidden">
          <div className="wrap flex min-h-full flex-col pt-4 pb-8">
            <nav aria-label={t.nav.main}>
              {[{ to: '/', label: t.nav.home }, ...links].map(({ to, label }) => (
                <NavLink key={to} to={to} end={to === '/'} onClick={() => setOpenOn(null)}
                  className={({ isActive }) => `block border-b border-line py-4 font-heading text-3xl ${isActive ? 'text-terrakota-deep' : 'text-lojuvard'}`}>
                  {label}
                </NavLink>
              ))}
            </nav>
            <div className="mt-auto flex flex-col gap-3 pt-8">
              <LangSwitch className="-ml-2 sm:hidden" />
              <Link to="/contact" onClick={() => setOpenOn(null)} className="btn btn-primary">{t.nav.contact}</Link>
              <a href={telegramLink()} target="_blank" rel="noreferrer" className="btn btn-outline">
                <Icon name="telegram" size={20} /> {t.common.telegram}
              </a>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
