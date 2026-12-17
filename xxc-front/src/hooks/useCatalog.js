import { useCallback, useEffect, useState } from 'react'

const PAGE_SIZE = 12
const EMPTY = { key: null, items: [], page: 0, totalPages: 0, error: false }

/**
 * Sahifalangan ro'yxat (mahsulotlar, portfolio).
 * Filtr o'zgarganda eski ro'yxat `loading` bilan ekranda qoladi — sahifa sakramaydi.
 * `fetchPage` modul darajasidagi funksiya bo'lishi kerak (masalan productApi.getAll).
 */
export function useCatalog(fetchPage, params) {
  const [attempt, setAttempt] = useState(0)
  const [state, setState] = useState(EMPTY)
  const [more, setMore] = useState({ loading: false, error: false })
  const query = JSON.stringify(params)
  const key = `${attempt}:${query}`

  useEffect(() => {
    let active = true
    fetchPage({ ...JSON.parse(query), page: 0, size: PAGE_SIZE })
      .then(({ data }) => active && setState({ key, items: data.content, page: 0, totalPages: data.totalPages, error: false }))
      .catch(() => active && setState({ ...EMPTY, key, error: true }))
    return () => { active = false }
  }, [fetchPage, query, key])

  const loadMore = async () => {
    setMore({ loading: true, error: false })
    try {
      const { data } = await fetchPage({ ...params, page: state.page + 1, size: PAGE_SIZE })
      setState((prev) => prev.key === key
        ? { ...prev, items: [...prev.items, ...data.content], page: prev.page + 1, totalPages: data.totalPages }
        : prev)
      setMore({ loading: false, error: false })
    } catch {
      setMore({ loading: false, error: true })
    }
  }

  const retry = useCallback(() => setAttempt((n) => n + 1), [])

  return {
    items: state.items,
    error: state.error && state.key === key,
    loading: state.key !== key,
    hasMore: state.page + 1 < state.totalPages,
    more,
    loadMore,
    retry,
  }
}
