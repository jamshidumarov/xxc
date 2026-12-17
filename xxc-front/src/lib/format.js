/** 125000 → "125 000" (uzilmas bo'shliq bilan) */
export const formatPrice = (value) => new Intl.NumberFormat('ru-RU').format(value)
