import api from './axios'

export const sendMessage = (data) => api.post('/messages', data)
export const getConversation = (otherUserId) => api.get(`/messages/conversation/${otherUserId}`)
export const getContacts = () => api.get('/messages/contacts')
