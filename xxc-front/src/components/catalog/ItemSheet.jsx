import { sortedImages } from '../../lib/images'
import Gallery from '../ui/Gallery'
import Sheet from '../ui/Sheet'

/** Ish yoki mahsulotning to'liq ko'rinishi: chapda galereya, o'ngda ma'lumot va harakat tugmalari. */
export default function ItemSheet({ item, title, description, highlight, facts, actions, onClose }) {
  return (
    <Sheet label={title} onClose={onClose} className="md:h-[min(86vh,820px)] md:w-[min(92vw,1240px)]">
      <div className="flex h-full flex-col max-md:overflow-y-auto md:grid md:grid-cols-[1.45fr_1fr]">
        <div className="min-h-0 max-md:shrink-0"><Gallery images={sortedImages(item)} alt={title} /></div>
        <div className="flex min-h-0 flex-col md:overflow-y-auto">
          <div className="flex-1 p-6 md:p-9 md:pt-16">
            <h2 className="text-2xl leading-tight font-semibold md:text-[1.75rem]">{title}</h2>
            {highlight}
            {description && <p className="mt-4 text-ink-2">{description}</p>}
            <dl className="mt-6 border-t border-line">
              {facts.filter(([, value]) => value).map(([term, value]) => (
                <div key={term} className="grid grid-cols-[8rem_1fr] gap-4 border-b border-line py-2.5">
                  <dt className="text-ink-3">{term}</dt>
                  <dd className="font-medium">{value}</dd>
                </div>
              ))}
            </dl>
          </div>
          <div className="sticky bottom-0 flex flex-col gap-3 border-t border-line bg-white p-4 md:px-9 md:py-6">{actions}</div>
        </div>
      </div>
    </Sheet>
  )
}
