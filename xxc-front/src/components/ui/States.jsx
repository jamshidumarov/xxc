import { useLang } from '../../i18n/useLang'
import Icon from './Icon'

export function ErrorState({ onRetry }) {
  const { t } = useLang()
  return (
    <div role="alert" className="border border-line bg-white px-6 py-14 text-center">
      <h2 className="text-xl font-semibold">{t.common.errorTitle}</h2>
      <p className="mt-2 text-ink-2">{t.common.errorDesc}</p>
      <button type="button" onClick={onRetry} className="btn btn-outline mt-6">{t.common.retry}</button>
    </div>
  )
}

export function EmptyState({ icon = 'vase', children, action }) {
  return (
    <div className="border border-line bg-white px-6 py-14 text-center text-ink-2">
      <Icon name={icon} size={48} strokeWidth={1.25} className="mx-auto mb-4 text-feruza" />
      <p>{children}</p>
      {action && <div className="mt-6">{action}</div>}
    </div>
  )
}

export function LoadMore({ list }) {
  const { t } = useLang()
  if (!list.hasMore) return null
  return (
    <div className="mt-12 text-center">
      {list.more.error && <p role="alert" className="mb-3 text-danger">{t.common.errorTitle}. {t.common.errorDesc}</p>}
      <button type="button" onClick={list.loadMore} disabled={list.more.loading} className="btn btn-outline">
        {list.more.loading ? `${t.common.loading}…` : t.common.loadMore}
      </button>
    </div>
  )
}
