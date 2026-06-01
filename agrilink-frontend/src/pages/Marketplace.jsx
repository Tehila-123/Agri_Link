import { useState, useEffect, useCallback } from 'react'
import { getProducts, searchProducts } from '../api/products'
import { useWebSocket } from '../hooks/useWebSocket'
import ProductCard from '../components/ProductCard'
import toast from 'react-hot-toast'
import { Search, SlidersHorizontal, Zap } from 'lucide-react'

const CATEGORIES = ['All', 'Vegetables', 'Fruits', 'Grains', 'Dairy', 'Poultry', 'Livestock', 'Herbs', 'Other']

export default function Marketplace() {
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('All')
  const [liveEvents, setLiveEvents] = useState([])

  const fetchProducts = useCallback(async () => {
    setLoading(true)
    try {
      const params = {}
      if (query) params.query = query
      if (category !== 'All') params.category = category
      const { data } = query || category !== 'All'
        ? await searchProducts(params)
        : await getProducts()
      setProducts(data)
    } catch {
      toast.error('Failed to load products')
    } finally {
      setLoading(false)
    }
  }, [query, category])

  useEffect(() => { fetchProducts() }, [fetchProducts])

  // Live market feed
  useWebSocket('/ws/market', (event) => {
    const label = event.type === 'PRODUCT_CREATED'
      ? `New: ${event.product?.name}`
      : event.type === 'PRODUCT_UPDATED'
      ? `Updated: ${event.product?.name}`
      : `Removed: ${event.product?.name}`

    setLiveEvents(prev => [{ label, id: Date.now() }, ...prev.slice(0, 4)])

    // Refresh product list on events
    fetchProducts()
  })

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Marketplace</h1>
          <p className="text-gray-500 text-sm mt-1">{products.length} products available</p>
        </div>
        {liveEvents.length > 0 && (
          <div className="hidden md:flex items-center gap-2 bg-primary-50 border border-primary-200 rounded-lg px-3 py-2">
            <Zap className="w-4 h-4 text-primary-600 shrink-0" />
            <span className="text-xs text-primary-700 font-medium">{liveEvents[0].label}</span>
          </div>
        )}
      </div>

      {/* Search & Filter */}
      <div className="flex flex-col sm:flex-row gap-3 mb-6">
        <div className="relative flex-1">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
          <input
            type="text"
            className="input-field pl-9"
            placeholder="Search products..."
            value={query}
            onChange={e => setQuery(e.target.value)}
          />
        </div>
        <div className="flex items-center gap-2 overflow-x-auto pb-1">
          <SlidersHorizontal className="w-4 h-4 text-gray-400 shrink-0" />
          {CATEGORIES.map(cat => (
            <button
              key={cat}
              onClick={() => setCategory(cat)}
              className={`shrink-0 px-3 py-1.5 rounded-full text-sm font-medium transition-colors ${
                category === cat
                  ? 'bg-primary-600 text-white'
                  : 'bg-white border border-gray-200 text-gray-600 hover:border-primary-300'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      {/* Live feed ticker */}
      {liveEvents.length > 0 && (
        <div className="md:hidden flex items-center gap-2 bg-primary-50 border border-primary-200 rounded-lg px-3 py-2 mb-4">
          <Zap className="w-4 h-4 text-primary-600 shrink-0" />
          <span className="text-xs text-primary-700 font-medium">{liveEvents[0].label}</span>
        </div>
      )}

      {/* Grid */}
      {loading ? (
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
          {Array.from({ length: 8 }).map((_, i) => (
            <div key={i} className="card animate-pulse">
              <div className="aspect-video bg-gray-200 rounded-lg mb-4" />
              <div className="h-4 bg-gray-200 rounded mb-2" />
              <div className="h-3 bg-gray-100 rounded w-2/3" />
            </div>
          ))}
        </div>
      ) : products.length === 0 ? (
        <div className="text-center py-20 text-gray-400">
          <Search className="w-12 h-12 mx-auto mb-3 opacity-30" />
          <p className="text-lg font-medium">No products found</p>
          <p className="text-sm">Try adjusting your search or filters</p>
        </div>
      ) : (
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
          {products.map(p => <ProductCard key={p.id} product={p} />)}
        </div>
      )}
    </div>
  )
}
