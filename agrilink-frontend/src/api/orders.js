import api from './axios'

export const createOrder = (data) => api.post('/orders', data)
export const getBuyerOrders = () => api.get('/orders/buyer')
export const getFarmerOrders = () => api.get('/orders/farmer')
export const updateOrderStatus = (id, status) => api.put(`/orders/${id}/status`, null, { params: { status } })
