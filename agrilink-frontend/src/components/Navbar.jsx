import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useState, useEffect } from 'react'
import { getUnreadCount } from '../api/notifications'
import { useWebSocket } from '../hooks/useWebSocket'
import { Bell, ShoppingBag, MessageSquare, LogOut, User, Leaf } from 'lucide-react'

export default function Navbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [unread, setUnread] = useState(0)

  useEffect(() => {
    if (user) {
      getUnreadCount().then(r => setUnread(r.data.count)).catch(() => {})
    }
  }, [user])

  // Increment badge on new notification via WebSocket
  useWebSocket(
    user ? `/ws/notifications?token=${user.token}` : null,
    () => setUnread(n => n + 1),
    !!user
  )

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <nav className="bg-white border-b border-gray-200 sticky top-0 z-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* Logo */}
          <Link to="/" className="flex items-center gap-2 text-primary-700 font-bold text-xl">
            <Leaf className="w-6 h-6" />
            AgriLink
          </Link>

          {/* Nav links */}
          <div className="hidden md:flex items-center gap-6">
            <Link to="/marketplace" className="text-gray-600 hover:text-primary-600 font-medium transition-colors">
              Marketplace
            </Link>
            {user && (
              <>
                <Link to="/dashboard" className="text-gray-600 hover:text-primary-600 font-medium transition-colors">
                  Dashboard
                </Link>
                <Link to="/orders" className="text-gray-600 hover:text-primary-600 font-medium transition-colors">
                  Orders
                </Link>
                <Link to="/offers" className="text-gray-600 hover:text-primary-600 font-medium transition-colors">
                  Offers
                </Link>
              </>
            )}
          </div>

          {/* Right side */}
          <div className="flex items-center gap-3">
            {user ? (
              <>
                <Link to="/chat" className="p-2 text-gray-500 hover:text-primary-600 transition-colors" title="Messages">
                  <MessageSquare className="w-5 h-5" />
                </Link>
                <Link to="/notifications" className="relative p-2 text-gray-500 hover:text-primary-600 transition-colors" title="Notifications">
                  <Bell className="w-5 h-5" />
                  {unread > 0 && (
                    <span className="absolute top-1 right-1 w-4 h-4 bg-red-500 text-white text-xs rounded-full flex items-center justify-center">
                      {unread > 9 ? '9+' : unread}
                    </span>
                  )}
                </Link>
                <Link to="/profile" className="flex items-center gap-2 text-sm text-gray-700 hover:text-primary-600 transition-colors">
                  <User className="w-5 h-5" />
                  <span className="hidden sm:block">{user.fullName?.split(' ')[0]}</span>
                </Link>
                <button onClick={handleLogout} className="p-2 text-gray-500 hover:text-red-500 transition-colors" title="Logout">
                  <LogOut className="w-5 h-5" />
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn-secondary text-sm py-1.5 px-3">Login</Link>
                <Link to="/register" className="btn-primary text-sm py-1.5 px-3">Sign Up</Link>
              </>
            )}
          </div>
        </div>
      </div>
    </nav>
  )
}
