import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api/v1',
  headers: { 'Content-Type': 'application/json' },
})

export const productApi = {
  getAll: (params) => api.get('/products', { params }),
  getById: (id) => api.get(`/products/${id}`),
}

export const portfolioApi = {
  getAll: (params) => api.get('/portfolio', { params }),
  getFeatured: () => api.get('/portfolio/featured'),
  getById: (id) => api.get(`/portfolio/${id}`),
}

export const contactApi = {
  submit: (formData) => api.post('/contacts', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  }),
}

export const certificateApi = {
  getAll: (params) => api.get('/certificates', { params }),
}

export default api
