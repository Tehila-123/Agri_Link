import api from './axios'

export const getProducts = () => api.get('/products')
export const getProduct = (id) => api.get(`/products/${id}`)
export const getFarmerProducts = (farmerId) => api.get(`/products/farmer/${farmerId}`)
export const searchProducts = (params) => api.get('/products/search', { params })
export const createProduct = (data) => api.post('/products', data)
export const updateProduct = (id, data) => api.put(`/products/${id}`, data)
export const deleteProduct = (id) => api.delete(`/products/${id}`)
