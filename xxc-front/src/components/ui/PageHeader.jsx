/** Ichki sahifalarning bir xil sarlavhasi: katta nom va bitta tushuntiruvchi gap. */
export default function PageHeader({ title, description }) {
  return (
    <header className="wrap pt-28 pb-8 md:pt-36 md:pb-12">
      <h1 className="font-heading text-title text-lojuvard">{title}</h1>
      {description && <p className="mt-4 max-w-[58ch] text-lg text-ink-2">{description}</p>}
    </header>
  )
}
