import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'

/**
 * Ochiq turgan element URL'dagi ?item=<id> da saqlanadi: havolani ulashish mumkin,
 * brauzerning "orqaga" tugmasi esa oynani yopadi.
 */
export function useSelectedItem(items, fetchById) {
  const [searchParams, setSearchParams] = useSearchParams()
  const [fetched, setFetched] = useState(null)
  const id = searchParams.get('item')
  const listed = items.find((item) => item.id === id)
  const needsFetch = Boolean(id) && !listed

  useEffect(() => {
    if (!needsFetch) return
    let active = true
    fetchById(id).then(({ data }) => active && setFetched(data)).catch(() => {})
    return () => { active = false }
  }, [needsFetch, id, fetchById])

  const close = () => setSearchParams((prev) => {
    prev.delete('item')
    return prev
  }, { replace: true, preventScrollReset: true })

  /** Joriy filtrlarni saqlagan holda elementni ochadigan havola. */
  const hrefFor = (itemId) => {
    const next = new URLSearchParams(searchParams)
    next.set('item', itemId)
    return `?${next}`
  }

  return { selected: listed ?? (id && fetched?.id === id ? fetched : null), close, hrefFor }
}
