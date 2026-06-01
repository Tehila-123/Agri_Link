import { Link } from 'react-router-dom'
import { MapPin, Package, Tag } from 'lucide-react'

export default function ProductCard({ product }) {
  const placeholderImg = `https://placehold.co/400x250/16a34a/ffffff?text=${encodeURIComponent(product.name)}`

  return (
    <Link to={`/products/${product.id}`} className="card hover:shadow-md transition-shadow group block">
      <div className="aspect-video rounded-lg overflow-hidden bg-gray-100 mb-4">
        <img
          src={product.imageUrl || placeholderImg}
          alt={product.name}
          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
          onError={(e) => { e.target.src = placeholderImg }}
        />
      </div>

      <div className="space-y-2">
        <div className="flex items-start justify-between gap-2">
          <h3 className="font-semibold text-gray-900 group-hover:text-primary-600 transition-colors line-clamp-1">
            {product.name}
          </h3>
          <span className="badge bg-primary-100 text-primary-700 shrink-0">
            {product.category}
          </span>
        </div>

        <p className="text-gray-500 text-sm line-clamp-2">{product.description}</p>

        <div className="flex items-center gap-4 text-sm text-gray-500">
          <span className="flex items-center gap-1">
            <MapPin className="w-3.5 h-3.5" />
            {product.location}
          </span>
          <span className="flex items-center gap-1">
            <Package className="w-3.5 h-3.5" />
            {product.quantity} {product.unit || 'units'}
          </span>
        </div>

        <div className="flex items-center justify-between pt-1">
          <span className="text-lg font-bold text-primary-700">
            ${product.price?.toFixed(2)}
            <span className="text-xs font-normal text-gray-500 ml-1">/ {product.unit || 'unit'}</span>
          </span>
          <span className="text-xs text-gray-400">by {product.farmerName}</span>
        </div>
      </div>
    </Link>
  )
}
