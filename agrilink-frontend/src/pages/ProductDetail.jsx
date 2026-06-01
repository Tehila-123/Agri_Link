import { useState, useEffect } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { getProduct } from '../api/products'
import { createOffer } from '../api/offers'
import { createOrder } from '../api/orders'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'
import { MapPin, Package, ArrowLeft, MessageSquare, ShoppingCart, Tag } from 'lucide-react'

export default function ProductDetail() {
  const { id } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()
  const [product, setProduct] = useState(null)
  const [loading, setLoading] = useState(true)
  const [offerModal, setOfferModal] = useState(false)
  const [orderModal, setOrderModal] = useState(false)
  const [offerForm, setOfferForm] = useState({ offeredPrice: '', quantity: 1, message: '' })
  const [orderForm, setOrderForm] = useState({ quantity: 1, deliveryAddress: '', notes: '' })
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    getProduct(id)
      .then(r => setProduct(r.data))
      .catch(() => toast.error('Product not found'))
      .finally(() => setLoading(false))
  }, [id])

  const handleOffer = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      await createOffer({ productId: id, ...offerForm, offeredPrice: parseFloat(offerForm.offeredPrice), quantity: parseInt(offerForm.quantity) })
      toast.success('Offer sent!')
      setOfferModal(false)
    } catch (err) {
      toast.error(err.response?.data?.error || 'Failed to send offer')
    } finally {
      setSubmitting(false)
    }
  }

  const handleOrder = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      await createOrder({ productId: id, ...orderForm, quantity: parseInt(orderForm.quantity) })
      toast.success('Order placed!')
      setOrderModal(false)
      navigate('/orders')
    } catch (err) {
      toast.error(err.response?.data?.error || 'Failed to place order')
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return (
    <div className="max-w-4xl mx-auto px-4 py-12 animate-pulse">
      <div className="h-64 bg-gray-200 rounded-xl mb-6" />
      <div className="h-8 bg-gray-200 rounded w-1/2 mb-4" />
      <div className="h-4 bg-gray-100 rounded w-full mb-2" />
    </div>
  )

  if (!product) return <div className="text-center py-20 text-gray-400">Product not found</div>

  const isBuyer = user?.role === 'BUYER'
  const isOwner = user?.id === product.farmerId
  const placeholder = `https://placehold.co/800x400/16a34a/ffffff?text=${encodeURIComponent(product.name)}`

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <button onClick={() => navigate(-1)} className="flex items-center gap-2 text-gray-500 hover:text-gray-700 mb-6 transition-colors">
        <ArrowLeft className="w-4 h-4" /> Back
      </button>

      <div className="grid md:grid-cols-2 gap-8">
        {/* Image */}
        <div className="aspect-video md:aspect-square rounded-xl overflow-hidden bg-gray-100">
          <img
            src={product.imageUrl || placeholder}
            alt={product.name}
            className="w-full h-full object-cover"
            onError={e => { e.target.src = placeholder }}
          />
        </div>

        {/* Info */}
        <div className="space-y-4">
          <div className="flex items-start justify-between gap-3">
            <h1 className="text-2xl font-bold text-gray-900">{product.name}</h1>
            <span className="badge bg-primary-100 text-primary-700 shrink-0">{product.category}</span>
          </div>

          <p className="text-gray-600">{product.description}</p>

          <div className="flex items-center gap-6 text-sm text-gray-500">
            <span className="flex items-center gap-1.5"><MapPin className="w-4 h-4" />{product.location}</span>
            <span className="flex items-center gap-1.5"><Package className="w-4 h-4" />{product.quantity} {product.unit || 'units'} available</span>
          </div>

          <div className="py-4 border-t border-b border-gray-100">
            <div className="text-3xl font-bold text-primary-700">
              ${product.price?.toFixed(2)}
              <span className="text-base font-normal text-gray-500 ml-1">/ {product.unit || 'unit'}</span>
            </div>
            <p className="text-sm text-gray-500 mt-1">Listed by <span className="font-medium text-gray-700">{product.farmerName}</span></p>
          </div>

          {/* Actions */}
          {user && isBuyer && !isOwner && (
            <div className="flex flex-col sm:flex-row gap-3">
              <button onClick={() => setOrderModal(true)} className="btn-primary flex items-center justify-center gap-2 flex-1">
                <ShoppingCart className="w-4 h-4" /> Place Order
              </button>
              <button onClick={() => setOfferModal(true)} className="btn-secondary flex items-center justify-center gap-2 flex-1">
                <Tag className="w-4 h-4" /> Make Offer
              </button>
              <Link to={`/chat?userId=${product.farmerId}&userName=${encodeURIComponent(product.farmerName)}`} className="btn-secondary flex items-center justify-center gap-2">
                <MessageSquare className="w-4 h-4" /> Chat
              </Link>
            </div>
          )}
          {!user && (
            <Link to="/login" className="btn-primary block text-center">Login to Buy or Make Offer</Link>
          )}
          {isOwner && (
            <div className="text-sm text-gray-500 bg-gray-50 rounded-lg p-3">This is your listing.</div>
          )}
        </div>
      </div>

      {/* Offer Modal */}
      {offerModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-xl p-6 w-full max-w-md">
            <h2 className="text-lg font-semibold mb-4">Make an Offer</h2>
            <form onSubmit={handleOffer} className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Your Price (per unit)</label>
                <input type="number" step="0.01" min="0.01" className="input-field"
                  value={offerForm.offeredPrice} onChange={e => setOfferForm(f => ({ ...f, offeredPrice: e.target.value }))} required />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Quantity</label>
                <input type="number" min="1" max={product.quantity} className="input-field"
                  value={offerForm.quantity} onChange={e => setOfferForm(f => ({ ...f, quantity: e.target.value }))} required />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Message (optional)</label>
                <textarea className="input-field" rows={3} placeholder="Add a note to the farmer..."
                  value={offerForm.message} onChange={e => setOfferForm(f => ({ ...f, message: e.target.value }))} />
              </div>
              <div className="flex gap-3">
                <button type="submit" disabled={submitting} className="btn-primary flex-1">{submitting ? 'Sending...' : 'Send Offer'}</button>
                <button type="button" onClick={() => setOfferModal(false)} className="btn-secondary flex-1">Cancel</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Order Modal */}
      {orderModal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-xl p-6 w-full max-w-md">
            <h2 className="text-lg font-semibold mb-4">Place Order</h2>
            <form onSubmit={handleOrder} className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Quantity</label>
                <input type="number" min="1" max={product.quantity} className="input-field"
                  value={orderForm.quantity} onChange={e => setOrderForm(f => ({ ...f, quantity: e.target.value }))} required />
                <p className="text-xs text-gray-500 mt-1">
                  Total: ${(product.price * orderForm.quantity).toFixed(2)}
                </p>
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Delivery Address</label>
                <input type="text" className="input-field" placeholder="123 Main St, City, State"
                  value={orderForm.deliveryAddress} onChange={e => setOrderForm(f => ({ ...f, deliveryAddress: e.target.value }))} required />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Notes (optional)</label>
                <textarea className="input-field" rows={2}
                  value={orderForm.notes} onChange={e => setOrderForm(f => ({ ...f, notes: e.target.value }))} />
              </div>
              <div className="flex gap-3">
                <button type="submit" disabled={submitting} className="btn-primary flex-1">{submitting ? 'Placing...' : 'Place Order'}</button>
                <button type="button" onClick={() => setOrderModal(false)} className="btn-secondary flex-1">Cancel</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
