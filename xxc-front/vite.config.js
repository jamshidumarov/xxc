import process from 'node:process'
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// Telegram va ijtimoiy tarmoqlar og:image uchun to'liq manzil talab qiladi
const siteUrl = (process.env.SITE_URL || 'https://xxceramics.uz').replace(/\/$/, '')

export default defineConfig({
  plugins: [
    tailwindcss(),
    react(),
    { name: 'site-url', transformIndexHtml: (html) => html.replaceAll('%SITE_URL%', siteUrl) },
  ],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/media': 'http://localhost:8080',
    },
  },
})
