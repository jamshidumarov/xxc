import { lazy, Suspense, useEffect } from 'react'
import { Routes, Route, useLocation } from 'react-router-dom'
import Navbar from './components/layout/Navbar'
import Footer from './components/layout/Footer'
import Home from './pages/Home'
import { useLang } from './i18n/useLang'

const Portfolio = lazy(() => import('./pages/Portfolio'))
const Products = lazy(() => import('./pages/Products'))
const Certificates = lazy(() => import('./pages/Certificates'))
const About = lazy(() => import('./pages/About'))
const Contact = lazy(() => import('./pages/Contact'))
const NotFound = lazy(() => import('./pages/NotFound'))

const PAGE_TITLE_KEYS = {
  '/portfolio': 'portfolio',
  '/products': 'products',
  '/certificates': 'certificates',
  '/about': 'about',
  '/contact': 'contact',
}

export default function App() {
  const { pathname } = useLocation()
  const { t } = useLang()

  useEffect(() => {
    const key = PAGE_TITLE_KEYS[pathname]
    document.title = key ? `${t.nav[key]} — X&X Ceramics` : `X&X Ceramics — ${t.meta.tagline}`
  }, [pathname, t])

  // CSS'dagi smooth scroll sahifa almashganda ishlamasin
  useEffect(() => { window.scrollTo({ top: 0, behavior: 'instant' }) }, [pathname])

  return (
    <>
      <Navbar />
      <main id="main" tabIndex={-1} className="flex-1 outline-none">
        <Suspense fallback={<div className="min-h-svh" />}>
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/portfolio" element={<Portfolio />} />
            <Route path="/products" element={<Products />} />
            <Route path="/certificates" element={<Certificates />} />
            <Route path="/about" element={<About />} />
            <Route path="/contact" element={<Contact />} />
            <Route path="*" element={<NotFound />} />
          </Routes>
        </Suspense>
      </main>
      <Footer />
    </>
  )
}
