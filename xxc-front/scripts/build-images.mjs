// public/resources/*.jpg suratlaridan yengil WebP nusxalar va o'lchamlar manifestini yaratadi.
// Yangi surat qo'shilganda ishga tushiring:  npm run images
// Talab: `cwebp` (macOS: brew install webp)
import { execFileSync } from 'node:child_process'
import { mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const srcDir = join(root, 'public/resources')
const outDir = join(srcDir, 'webp')
const WIDTHS = [480, 960]

/** JPEG fayldan [eni, bo'yi] ni o'qiydi (SOF markeri). */
function jpegSize(buf) {
  let i = 2
  while (i < buf.length) {
    const marker = buf[i + 1]
    if (marker >= 0xc0 && marker <= 0xcf && ![0xc4, 0xc8, 0xcc].includes(marker)) {
      return [buf.readUInt16BE(i + 7), buf.readUInt16BE(i + 5)]
    }
    i += 2 + buf.readUInt16BE(i + 2)
  }
  throw new Error("JPEG o'lchami topilmadi")
}

rmSync(outDir, { recursive: true, force: true })
mkdirSync(outDir, { recursive: true })

const manifest = {}
for (const file of readdirSync(srcDir).filter((f) => f.endsWith('.jpg')).sort()) {
  const name = file.slice(0, -4)
  const input = join(srcDir, file)
  const [width, height] = jpegSize(readFileSync(input))
  const widths = [...WIDTHS.filter((w) => w < width), width]
  for (const w of widths) {
    execFileSync('cwebp', ['-quiet', '-q', '74', '-resize', String(w), '0', input, '-o', join(outDir, `${name}-${w}.webp`)])
  }
  manifest[name] = { width, height, widths }
}

writeFileSync(join(root, 'src/lib/resource-images.json'), `${JSON.stringify(manifest, null, 2)}\n`)
console.log(`${Object.keys(manifest).length} ta surat tayyor`)
