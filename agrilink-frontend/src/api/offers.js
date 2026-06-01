import api from './axios'

export const createOffer = (data) => api.post('/offers', data)
export const getBuyerOffers = () => api.get('/offers/buyer')
export const getFarmerOffers = () => api.get('/offers/farmer')
export const acceptOffer = (id) => api.put(`/offers/${id}/accept`)
export const rejectOffer = (id) => api.put(`/offers/${id}/reject`)
