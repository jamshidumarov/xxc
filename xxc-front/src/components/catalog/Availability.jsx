import { useLang } from '../../i18n/useLang'

const STYLES = {
  AVAILABLE: ['bg-ok', 'text-ok'],
  ORDER: ['bg-terrakota', 'text-terrakota-deep'],
  SOLD_OUT: ['bg-ink-3', 'text-ink-3'],
}

export default function Availability({ value = 'AVAILABLE', className = '' }) {
  const { t } = useLang()
  const [dot, text] = STYLES[value] ?? STYLES.AVAILABLE
  return (
    <p className={`flex items-center gap-2 font-medium ${text} ${className}`}>
      <span aria-hidden="true" className={`size-2 shrink-0 rotate-45 ${dot}`} />
      {t.products.availability[value]}
    </p>
  )
}
