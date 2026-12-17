import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import './index.css'
import App from './App.jsx'
import LanguageProvider from './i18n/LanguageProvider'

// Yangi versiya chiqqanda eski sahifa bo'laklari serverda qolmaydi: sahifani bir marta yangilaymiz
window.addEventListener('vite:preloadError', () => {
  if (sessionStorage.getItem('xxc_reloaded') === location.pathname) return
  sessionStorage.setItem('xxc_reloaded', location.pathname)
  location.reload()
})

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <LanguageProvider>
        <App />
      </LanguageProvider>
    </BrowserRouter>
  </StrictMode>,
)
