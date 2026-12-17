import { Link } from 'react-router-dom'
import { INSTAGRAM, PHONE, TELEGRAM } from '../../config/site'
import { useLang } from '../../i18n/useLang'

export default function Footer() {
  const { t } = useLang()
  const { nav, footer, contact } = t
  const links = [
    ['/portfolio', nav.portfolio], ['/products', nav.products], ['/about', nav.about],
    ['/certificates', nav.certificates], ['/contact', nav.contact],
  ]
  const channels = [
    [contact.telegram, TELEGRAM], [contact.instagram, INSTAGRAM], ...(PHONE ? [[contact.phoneLabel, PHONE]] : []),
  ]
  const external = (href) => href.startsWith('http') ? { target: '_blank', rel: 'noreferrer' } : {}

  return (
    <footer className="mt-auto bg-lojuvard-deep text-white/80">
      <div className="wrap grid gap-10 py-14 md:grid-cols-[2fr_1fr_1.4fr]">
        <div>
          <p className="font-heading text-3xl text-white">X&amp;X Ceramics</p>
          <p className="mt-3 max-w-[40ch]">{footer.desc}</p>
        </div>
        <nav aria-labelledby="footer-pages">
          <h2 id="footer-pages" className="font-semibold text-feruza-light">{footer.pages}</h2>
          <ul className="mt-2">
            {links.map(([to, label]) => (
              <li key={to}><Link to={to} className="inline-block py-1.5 hover:text-white hover:underline">{label}</Link></li>
            ))}
          </ul>
        </nav>
        <div>
          <h2 className="font-semibold text-feruza-light">{footer.contact}</h2>
          <ul className="mt-2">
            {channels.map(([name, { label, href }]) => (
              <li key={name}>
                <a href={href} {...external(href)} className="inline-block py-1.5 hover:text-white hover:underline">{name}: {label}</a>
              </li>
            ))}
            <li className="py-1.5">{contact.address}</li>
            <li className="py-1.5">{contact.hours}</li>
          </ul>
        </div>
      </div>
      <div className="wrap">
        <p className="border-t border-white/15 py-5 text-sm">© {new Date().getFullYear()} X&amp;X Ceramics. {footer.rights}</p>
      </div>
    </footer>
  )
}
