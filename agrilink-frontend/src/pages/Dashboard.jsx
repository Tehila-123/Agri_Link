import { useState, useEffect, useCallback } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { getFarmerProducts } from '../api/products'
import { getFarmerOffers, getBuyerOffers } from '../api/offers'
import { getFarmerOrders, getBuyerOrders } from '../api/orders'
import { getNotifications } from '../api/notifications'
import { getContacts } from '../api/messages'
import { useWebSocket } from '../hooks/useWebSocket'
import ProductCard from '../components/ProductCard'
import StatusBadge from '../components/StatusBadge'
import {
  Package, Tag, ShoppingBag, Bell, Plus, DollarSign,
  MessageSquare, RefreshCw, TrendingUp, Check, X
} from 'lucide-react'
import { acceptOffer, rejectOffer } from '../api/offers'
import { updateOrderStatus } from '../api/orders'
import toast from 'react-hot-toast'

function StatCard({ icon: Icon, label, value, color = 'primary', pulse }) {
  const colors = {
    primary: 'bg-primary-50 text-primary-600',
    blue:    'bg-blue-50 text-blue-600',
    yellow:  'bg-yellow-50 text-yellow-600',
    purple:  'bg-purple-50 text-purple-600',
    green:   'bg-green-50 text-green-600',
  }
  return (
    <div className={`card flex items-center gap-4 ${pulse ? 'ring-2 ring-primary-300 ring-offset-1' : ''}`}>
      <div className={`w-12 h-12 rounded-xl flex items-center justify-center shrink-0 ${colors[color]}`}>
        <Icon className="w-6 h-6" />
      </div>
      <div>
        <p className="text-2xl font-bold text-gray-900">{value}</p>
        <p className="text-sm text-gray-500">{label}</p>
      </div>
    </div>
  )
}

function formatTime(ts) {
  if (!ts) return ''
  const d = new Date(ts)
  const now = new Date()
  return d.toDateString() === now.toDateString()
    ? d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    : d.toLocaleDateString([], { month: 'short', day: 'numeric' })
}

export default function Dashboard() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const isFarmer = user?.role === 'FARMER'

  const [products, setProducts]       = useState([])
  const [offers, setOffers]           = useState([])
  const [orders, setOrders]           = useState([])
  const [notifications, setNotifs]    = useState([])
  const [contacts, setContacts]       = useState([])
  const [loading, setLoading]         = useState(true)
  const [refreshing, setRefreshing]   = useState(false)
  const [newActivity, setNewActivity] = useState(false) // pulse indicator

  const fetchAll = useCallback(async (silent = false) => {
    if (!silent) setLoading(true)
    else setRefreshing(true)
    try {
      const [offersRes, ordersRes, notifRes, contactsRes] = await Promise.all([
        isFarmer ? getFarmerOffers() : getBuyerOffers(),
        isFarmer ? getFarmerOrders() : getBuyerOrders(),
        getNotifications(),
        getContacts(),
      ])
      setOffers(offersRes.data)
      setOrders(ordersRes.data)
      setNotifs(notifRes.data.slice(0, 5))
      setContacts(contactsRes.data)

      if (isFarmer) {
        const prodRes = await getFarmerProducts(user.id)
        setProducts(prodRes.data)
      }
    } catch (e) {
      console.error(e)
    } finally {
      setLoading(false)
      setRefreshing(false)
    }
  }, [user, isFarmer])

  useEffect(() => { fetchAll() }, [fetchAll])

  // Real-time: refresh dashboard when notifications arrive (new offer, order, message)
  useWebSocket(
    user ? `/ws/notifications?token=${user.token}` : null,
    () => {
      setNewActivity(true)
      fetchAll(true)
      setTimeout(() => setNewActivity(false), 3000)
    },
    !!user
  )

  // Derived stats
  const revenue       = orders.filter(o => o.status === 'DELIVERED').reduce((s, o) => s + (o.totalAmount || 0), 0)
  const pendingOffers = offers.filter(o => o.status === 'PENDING').length
  const unreadMsgs    = contacts.reduce((s, c) => s + (c.unreadCount || 0), 0)
  const unreadNotifs  = notifications.filter(n => !n.isRead).length

  const handleAcceptOffer = async (id) => {
    try { await acceptOffer(id); toast.success('Offer accepted'); fetchAll(true) }
    catch { toast.error('Failed') }
  }
  const handleRejectOffer = async (id) => {
    try { await rejectOffer(id); toast.success('Offer rejected'); fetchAll(true) }
    catch { toast.error('Failed') }
  }
  const handleOrderStatus = async (id, status) => {
    try { await updateOrderStatus(id, status); toast.success(`Order marked ${status}`); fetchAll(true) }
    catch { toast.error('Failed') }
  }

  if (loading) return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {[1,2,3,4].map(i => <div key={i} className="card animate-pulse h-24" />)}
      </div>
      <div className="grid lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 card animate-pulse h-64" />
        <div className="card animate-pulse h-64" />
      </div>
    </div>
  )

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">

      {/* Header */}
      <div className="flex items-center justify-between flex-wrap gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">
            Welcome back, {user.fullName?.split(' ')[0]} 👋
          </h1>
          <p className="text-gray-500 text-sm mt-1">{isFarmer ? 'Farmer' : 'Buyer'} Dashboard</p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={() => fetchAll(true)}
            disabled={refreshing}
            className="btn-secondary flex items-center gap-2 text-sm py-1.5"
            title="Refresh data"
          >
            <RefreshCw className={`w-4 h-4 ${refreshing ? 'animate-spin' : ''}`} />
            Refresh
          </button>
          {isFarmer && (
            <Link to="/products/new" className="btn-primary flex items-center gap-2 text-sm">
              <Plus className="w-4 h-4" /> Add Product
            </Link>
          )}
        </div>
      </div>

      {/* Stats */}
      <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {isFarmer ? (
          <>
            <StatCard icon={Package}      label="Products Listed"     value={products.length}          color="primary" />
            <StatCard icon={Tag}          label="Pending Offers"       value={pendingOffers}            color="yellow"  pulse={newActivity && pendingOffers > 0} />
            <StatCard icon={ShoppingBag}  label="Total Orders"         value={orders.length}            color="blue"    pulse={newActivity} />
            <StatCard icon={DollarSign}   label="Revenue (Delivered)"  value={`$${revenue.toFixed(0)}`} color="green" />
          </>
        ) : (
          <>
            <StatCard icon={ShoppingBag}  label="My Orders"            value={orders.length}            color="primary" />
            <StatCard icon={Tag}          label="My Offers"             value={offers.length}            color="yellow" />
            <StatCard icon={Tag}          label="Pending Offers"        value={pendingOffers}            color="blue"    pulse={newActivity && pendingOffers > 0} />
            <StatCard icon={Bell}         label="Unread Notifications"  value={unreadNotifs}             color="purple"  pulse={newActivity && unreadNotifs > 0} />
          </>
        )}
      </div>

      {/* Main grid */}
      <div className="grid lg:grid-cols-3 gap-6">

        {/* ── LEFT / MAIN COLUMN ── */}
        <div className="lg:col-span-2 space-y-6">

          {/* Farmer: products */}
          {isFarmer && (
            <section>
              <div className="flex items-center justify-between mb-3">
                <h2 className="text-lg font-semibold text-gray-900">Your Products</h2>
                <Link to="/products/new" className="text-sm text-primary-600 hover:underline">+ Add new</Link>
              </div>
              {products.length === 0 ? (
                <div className="card text-center py-10 text-gray-400">
                  <Package className="w-8 h-8 mx-auto mb-2 opacity-30" />
                  <p className="text-sm">No products yet</p>
                  <Link to="/products/new" className="btn-primary mt-3 inline-block text-sm">List your first product</Link>
                </div>
              ) : (
                <div className="grid sm:grid-cols-2 gap-4">
                  {products.slice(0, 4).map(p => <ProductCard key={p.id} product={p} />)}
                </div>
              )}
            </section>
          )}

          {/* Buyer: recent orders */}
          {!isFarmer && (
            <section>
              <div className="flex items-center justify-between mb-3">
                <h2 className="text-lg font-semibold text-gray-900">Recent Orders</h2>
                <Link to="/orders" className="text-sm text-primary-600 hover:underline">View all</Link>
              </div>
              {orders.length === 0 ? (
                <div className="card text-center py-10 text-gray-400">
                  <ShoppingBag className="w-8 h-8 mx-auto mb-2 opacity-30" />
                  <p className="text-sm">No orders yet</p>
                  <Link to="/marketplace" className="btn-primary mt-3 inline-block text-sm">Browse marketplace</Link>
                </div>
              ) : (
                <div className="space-y-2">
                  {orders.slice(0, 5).map(order => (
                    <div key={order.id} className="card flex items-center justify-between gap-4 py-3">
                      <div>
                        <p className="font-medium text-gray-900 text-sm">{order.productName}</p>
                        <p className="text-xs text-gray-500">
                          Farmer: {order.farmerName} · Qty: {order.quantity} · ${order.totalAmount?.toFixed(2)}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <StatusBadge status={order.status} />
                        <Link to={`/chat?userId=${order.farmerId}&userName=${encodeURIComponent(order.farmerName)}`}
                          className="p-1.5 text-gray-400 hover:text-primary-600 transition-colors" title="Chat with farmer">
                          <MessageSquare className="w-4 h-4" />
                        </Link>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>
          )}

          {/* Farmer: incoming orders with quick actions */}
          {isFarmer && (
            <section>
              <div className="flex items-center justify-between mb-3">
                <h2 className="text-lg font-semibold text-gray-900">Recent Orders</h2>
                <Link to="/orders" className="text-sm text-primary-600 hover:underline">View all</Link>
              </div>
              {orders.length === 0 ? (
                <div className="card text-center py-8 text-gray-400 text-sm">No orders yet</div>
              ) : (
                <div className="space-y-2">
                  {orders.slice(0, 5).map(order => (
                    <div key={order.id} className="card flex items-center justify-between gap-3 py-3 flex-wrap">
                      <div className="min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <p className="font-medium text-gray-900 text-sm">{order.productName}</p>
                          <StatusBadge status={order.status} />
                        </div>
                        <p className="text-xs text-gray-500 mt-0.5">
                          {order.buyerName} · Qty {order.quantity} · ${order.totalAmount?.toFixed(2)}
                        </p>
                      </div>
                      <div className="flex items-center gap-2 shrink-0">
                        {order.status === 'PENDING' && (
                          <button onClick={() => handleOrderStatus(order.id, 'CONFIRMED')}
                            className="text-xs bg-primary-50 hover:bg-primary-100 text-primary-700 px-2 py-1 rounded-lg transition-colors">
                            Confirm
                          </button>
                        )}
                        <Link to={`/chat?userId=${order.buyerId}&userName=${encodeURIComponent(order.buyerName)}`}
                          className="p-1.5 text-gray-400 hover:text-primary-600 transition-colors" title="Chat with buyer">
                          <MessageSquare className="w-4 h-4" />
                        </Link>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>
          )}

          {/* Messages panel — visible to both roles */}
          <section>
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-lg font-semibold text-gray-900 flex items-center gap-2">
                Messages
                {unreadMsgs > 0 && (
                  <span className="w-5 h-5 bg-primary-600 text-white text-xs rounded-full flex items-center justify-center">
                    {unreadMsgs > 9 ? '9+' : unreadMsgs}
                  </span>
                )}
              </h2>
              <Link to="/chat" className="text-sm text-primary-600 hover:underline">Open chat</Link>
            </div>
            {contacts.length === 0 ? (
              <div className="card text-center py-8 text-gray-400 text-sm">
                <MessageSquare className="w-8 h-8 mx-auto mb-2 opacity-30" />
                <p>No messages yet</p>
              </div>
            ) : (
              <div className="card divide-y divide-gray-50 p-0 overflow-hidden">
                {contacts.slice(0, 5).map(contact => (
                  <Link
                    key={contact.userId}
                    to={`/chat?userId=${contact.userId}&userName=${encodeURIComponent(contact.userName)}`}
                    className="flex items-center gap-3 px-4 py-3 hover:bg-gray-50 transition-colors"
                  >
                    <div className="w-9 h-9 rounded-full bg-primary-100 flex items-center justify-center text-primary-700 font-semibold text-sm shrink-0">
                      {contact.userName?.charAt(0).toUpperCase()}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between gap-1">
                        <span className="text-sm font-medium text-gray-900 truncate">{contact.userName}</span>
                        <span className="text-xs text-gray-400 shrink-0">{formatTime(contact.lastMessageTime)}</span>
                      </div>
                      <p className="text-xs text-gray-500 truncate">{contact.lastMessage}</p>
                    </div>
                    {contact.unreadCount > 0 && (
                      <span className="w-5 h-5 bg-primary-600 text-white text-xs rounded-full flex items-center justify-center shrink-0">
                        {contact.unreadCount}
                      </span>
                    )}
                  </Link>
                ))}
              </div>
            )}
          </section>
        </div>

        {/* ── RIGHT COLUMN ── */}
        <div className="space-y-6">

          {/* Offers with quick accept/reject for farmers */}
          <section>
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-lg font-semibold text-gray-900">
                {isFarmer ? 'Incoming Offers' : 'My Offers'}
              </h2>
              <Link to="/offers" className="text-sm text-primary-600 hover:underline">View all</Link>
            </div>
            {offers.length === 0 ? (
              <div className="card text-center py-8 text-gray-400 text-sm">No offers yet</div>
            ) : (
              <div className="space-y-2">
                {offers.slice(0, 5).map(offer => (
                  <div key={offer.id} className="card py-3 space-y-2">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <p className="font-medium text-gray-900 text-sm truncate">{offer.productName}</p>
                        <p className="text-xs text-gray-500">
                          {isFarmer ? `From: ${offer.buyerName}` : `$${offer.offeredPrice?.toFixed(2)}`}
                          {' · '}Qty {offer.quantity}
                        </p>
                      </div>
                      <StatusBadge status={offer.status} />
                    </div>
                    {isFarmer && offer.status === 'PENDING' && (
                      <div className="flex gap-2">
                        <button onClick={() => handleAcceptOffer(offer.id)}
                          className="flex-1 flex items-center justify-center gap-1 text-xs bg-green-50 hover:bg-green-100 text-green-700 py-1.5 rounded-lg transition-colors">
                          <Check className="w-3 h-3" /> Accept
                        </button>
                        <button onClick={() => handleRejectOffer(offer.id)}
                          className="flex-1 flex items-center justify-center gap-1 text-xs bg-red-50 hover:bg-red-100 text-red-700 py-1.5 rounded-lg transition-colors">
                          <X className="w-3 h-3" /> Reject
                        </button>
                        <Link to={`/chat?userId=${offer.buyerId}&userName=${encodeURIComponent(offer.buyerName)}`}
                          className="p-1.5 text-gray-400 hover:text-primary-600 transition-colors" title="Chat">
                          <MessageSquare className="w-4 h-4" />
                        </Link>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Notifications */}
          <section>
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-lg font-semibold text-gray-900">Notifications</h2>
              <Link to="/notifications" className="text-sm text-primary-600 hover:underline">View all</Link>
            </div>
            {notifications.length === 0 ? (
              <div className="card text-center py-8 text-gray-400 text-sm">No notifications</div>
            ) : (
              <div className="space-y-2">
                {notifications.map(n => (
                  <div key={n.id} className={`card py-3 ${!n.isRead ? 'border-l-4 border-l-primary-500' : ''}`}>
                    <p className="font-medium text-gray-900 text-sm">{n.title}</p>
                    <p className="text-xs text-gray-500 mt-0.5">{n.message}</p>
                    <p className="text-xs text-gray-400 mt-1">{formatTime(n.createdAt)}</p>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  )
}
