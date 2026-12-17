import { useEffect, useRef } from 'react'
import { useLang } from '../../i18n/useLang'
import Icon from './Icon'

/** Native <dialog>: fokus tutqichi, Esc va orqa fonni bloklash brauzer tomonidan bajariladi. */
export default function Sheet({ label, onClose, children, className = '' }) {
  const { t } = useLang()
  const ref = useRef(null)

  useEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    return () => dialog.close()
  }, [])

  return (
    <dialog ref={ref} aria-label={label}
      onCancel={(e) => { e.preventDefault(); onClose() }}
      onClick={(e) => { if (e.target === e.currentTarget) onClose() }}
      className={`sheet m-auto max-h-none max-w-none overflow-hidden bg-white p-0 text-ink max-md:h-dvh max-md:w-full ${className}`}>
      {children}
      <button type="button" onClick={onClose} aria-label={t.common.close}
        className="absolute top-0 right-0 flex size-12 items-center justify-center bg-lojuvard text-white transition-colors hover:bg-terrakota-deep">
        <Icon name="close" size={22} strokeWidth={2} />
      </button>
    </dialog>
  )
}
