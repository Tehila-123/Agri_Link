import { useState, useEffect } from 'react'
import { useAuth } from '../context/AuthContext'
import { getBuyerOffers, getFarmerOffers, acceptOffer, rejectOffer } from '../api/offers'
import StatusBadge from '../components/StatusBadge'
import toast from 'react-hot-toast'
import { Tag, Check, X } from 'lucide-react'

export default function Offers() {
  const { user } = useAuth()
  const [offers, setOffers] = useState([])
  const [loading, setLoading] = useState(true)

  const fetchOffers = async () => {
    try {
      const { data } = user.role === 'FARMER'
        ? await getFarmerOffers()
        : await getBuyerOffers()
      setOffers(data)
    } catch {
      toast.error('Failed to load offers')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchOffers() }, [user])

  const handleAccept = async (id) => {
    try {
      await acceptOffer(id)
      toast.success('Offer accepted')
      fetchOffers()
    } catch (err) {
      toast.error(err.response?.data?.error || 'Failed to accept offer')
    }
  }

  const handleReject = async (id) => {
    try {
      await rejectOffer(id)
      toast.success('Offer rejected')
      fetchOffers()
    } catch (err) {
      toast.error(err.response?.data?.error || 'Failed to reject offer')
    }
  }

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-6 flex items-center gap-2">
        <Tag className="w-6 h-6 text-primary-600" />
        {user.role === 'FARMER' ? 'Incoming Offers' : 'My Offers'}
      </h1>

      {loading ? (
        <div className="space-y-4">
          {[1, 2, 3].map(i => (
            <div key={i} className="card animate-pulse h-24" />
          ))}
        </div>
      ) : offers.length === 0 ? (
        <div className="card text-center py-16 text-gray-400">
          <Tag className="w-10 h-10 mx-auto mb-3 opacity-30" />
          <p>No offers yet</p>
        </div>
      ) : (
        <div className="space-y-4">
          {offers.map(offer => (
            <div key={offer.id} className="card flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="font-semibold text-gray-900">{offer.productName}</span>
                  <StatusBadge status={offer.status} />
                </div>
                <p className="text-sm text-gray-500">
                  {user.role === 'FARMER'
                    ? `From: ${offer.buyerName}`
                    : `To farmer`}
                  {' · '}Qty: {offer.quantity}
                  {' · '}Offered: <span className="font-medium text-primary-700">${offer.offeredPrice?.toFixed(2)}</span>
                </p>
                {offer.message && (
                  <p className="text-sm text-gray-400 italic">"{offer.message}"</p>
                )}
                <p className="text-xs text-gray-400">{new Date(offer.createdAt).toLocaleDateString()}</p>
              </div>

              {user.role === 'FARMER' && offer.status === 'PENDING' && (
                <div className="flex gap-2 shrink-0">
                  <button onClick={() => handleAccept(offer.id)}
                    className="flex items-center gap-1.5 bg-green-50 hover:bg-green-100 text-green-700 font-medium py-1.5 px-3 rounded-lg text-sm transition-colors">
                    <Check className="w-4 h-4" /> Accept
                  </button>
                  <button onClick={() => handleReject(offer.id)}
                    className="flex items-center gap-1.5 bg-red-50 hover:bg-red-100 text-red-700 font-medium py-1.5 px-3 rounded-lg text-sm transition-colors">
                    <X className="w-4 h-4" /> Reject
                  </button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
