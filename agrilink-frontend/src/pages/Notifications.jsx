import { useState, useEffect } from 'react'
import { useAuth } from '../context/AuthContext'
import { getNotifications, markAsRead } from '../api/notifications'
import { useWebSocket } from '../hooks/useWebSocket'
import toast from 'react-hot-toast'
import { Bell, Check } from 'lucide-react'

const TYPE_COLORS = {
  NEW_OFFER: 'bg-blue-100 text-blue-700',
  OFFER_ACCEPTED: 'bg-green-100 text-green-700',
  OFFER_REJECTED: 'bg-red-100 text-red-700',
  NEW_MESSAGE: 'bg-purple-100 text-purple-700',
  ORDER_STATUS_CHANGE: 'bg-yellow-100 text-yellow-700',
  NEW_PRODUCT: 'bg-primary-100 text-primary-700',
}

export default function Notifications() {
  const { user } = useAuth()
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)

  const fetchNotifications = () => {
    getNotifications()
      .then(r => setNotifications(r.data))
      .catch(() => toast.error('Failed to load notifications'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { fetchNotifications() }, [])

  // Real-time new notifications
  useWebSocket(
    user ? `/ws/notifications?token=${user.token}` : null,
    (notification) => {
      setNotifications(prev => [notification, ...prev])
      toast(notification.title, { icon: '🔔' })
    },
    !!user
  )

  const handleMarkRead = async (id) => {
    try {
      await markAsRead(id)
      setNotifications(prev => prev.map(n => n.id === id ? { ...n, isRead: true } : n))
    } catch {}
  }

  return (
    <div className="max-w-2xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-6 flex items-center gap-2">
        <Bell className="w-6 h-6 text-primary-600" /> Notifications
      </h1>

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map(i => <div key={i} className="card animate-pulse h-16" />)}
        </div>
      ) : notifications.length === 0 ? (
        <div className="card text-center py-16 text-gray-400">
          <Bell className="w-10 h-10 mx-auto mb-3 opacity-30" />
          <p>No notifications yet</p>
        </div>
      ) : (
        <div className="space-y-3">
          {notifications.map(n => (
            <div key={n.id} className={`card flex items-start gap-4 transition-opacity ${n.isRead ? 'opacity-60' : ''}`}>
              <div className={`badge shrink-0 mt-0.5 ${TYPE_COLORS[n.type] || 'bg-gray-100 text-gray-700'}`}>
                {n.type?.replace(/_/g, ' ')}
              </div>
              <div className="flex-1 min-w-0">
                <p className="font-medium text-gray-900 text-sm">{n.title}</p>
                <p className="text-gray-500 text-sm">{n.message}</p>
                <p className="text-xs text-gray-400 mt-1">{new Date(n.createdAt).toLocaleString()}</p>
              </div>
              {!n.isRead && (
                <button onClick={() => handleMarkRead(n.id)}
                  className="shrink-0 p-1.5 text-gray-400 hover:text-primary-600 transition-colors" title="Mark as read">
                  <Check className="w-4 h-4" />
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
