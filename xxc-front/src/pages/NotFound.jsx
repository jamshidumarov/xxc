import { Link } from 'react-router-dom'
import { useLang } from '../i18n/useLang'
import PageHeader from '../components/ui/PageHeader'

export default function NotFound() {
  const { t } = useLang()
  return (
    <>
      <PageHeader title={t.notFound.title} description={t.notFound.desc} />
      <div className="wrap pb-28"><Link to="/" className="btn btn-primary">{t.notFound.home}</Link></div>
    </>
  )
}
