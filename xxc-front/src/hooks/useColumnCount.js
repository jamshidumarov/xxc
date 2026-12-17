import { useSyncExternalStore } from 'react'

const QUERIES = [['(min-width: 1024px)', 3], ['(min-width: 640px)', 2]]

const subscribe = (notify) => {
  const lists = QUERIES.map(([query]) => window.matchMedia(query))
  lists.forEach((list) => list.addEventListener('change', notify))
  return () => lists.forEach((list) => list.removeEventListener('change', notify))
}

const getCount = () => QUERIES.find(([query]) => window.matchMedia(query).matches)?.[1] ?? 1

/** Ekran eniga qarab ustunlar soni: 1 / 2 / 3. */
export const useColumnCount = () => useSyncExternalStore(subscribe, getCount)
