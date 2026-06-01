import { useState, useEffect } from 'react'
import { useAuth } from '../context/AuthContext'
import { getBuyerOrders, getFarmerOrders, updateOrderStatus } from '../api/orders'
import StatusBadge from '../components/StatusBadge'
import toast from 'react-hot-toast'
import { ShoppingBag, ChevronDown } from 'lucide-react'

const FARMER_TRANSITIONS = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
}

export default function Orders() {
  const { user } = useAuth()
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)

  const fetchOrders = async () => {
    try {
      const { data } = user.role === 'FARMER'
        ? await getFarmerOrders()
        : await getBuyerOrders()
      setOrders(data)
    } catch {
      toast.error('Failed to load orders')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchOrders() }, [user])

  const handleStatusChange = async (orderId, status) => {
    try {
      await updateOrderStatus(orderId, status)
      toast.success(`Order marked as ${status}`)
      fetchOrders()
    } catch (err) {
      toast.error(err.response?.data?.error || 'Failed to update status')
    }
  }

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-6 flex items-center gap-2">
        <ShoppingBag className="w-6 h-6 text-primary-600" />
        {user.role === 'FARMER' ? 'Incoming Orders' : 'My Orders'}
      </h1>

      {loading ? (
        <div className="space-y-4">
          {[1, 2, 3].map(i => <div key={i} className="card animate-pulse h-28" />)}
        </div>
      ) : orders.length === 0 ? (
        <div className="card text-center py-16 text-gray-400">
          <ShoppingBag className="w-10 h-10 mx-auto mb-3 opacity-30" />
          <p>No orders yet</p>
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map(order => {
            const transitions = FARMER_TRANSITIONS[order.status] || []
            return (
              <div key={order.id} className="card">
                <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
                  <div className="space-y-1.5">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="font-semibold text-gray-900">{order.productName}</span>
                      <StatusBadge status={order.status} />
                    </div>
                    <p className="text-sm text-gray-500">
                      {user.role === 'FARMER' ? `Buyer: ${order.buyerName}` : `Farmer: ${order.farmerName}`}
                      {' · '}Qty: {order.quantity}
                      {' · '}Total: <span className="font-semibold text-primary-700">${order.totalAmount?.toFixed(2)}</span>
                    </p>
                    {order.deliveryAddress && (
                      <p className="text-sm text-gray-400">📍 {order.deliveryAddress}</p>
                    )}
                    <p className="text-xs text-gray-400">{new Date(order.createdAt).toLocaleDateString()}</p>
                  </div>

                  {user.role === 'FARMER' && transitions.length > 0 && (
                    <div className="flex gap-2 shrink-0 flex-wrap">
                      {transitions.map(status => (
                        <button
                          key={status}
                          onClick={() => handleStatusChange(order.id, status)}
                          className={`text-sm font-medium py-1.5 px-3 rounded-lg transition-colors ${
                            status === 'CANCELLED'
                              ? 'bg-red-50 hover:bg-red-100 text-red-700'
                              : 'bg-primary-50 hover:bg-primary-100 text-primary-700'
                          }`}
                        >
                          Mark {status}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
