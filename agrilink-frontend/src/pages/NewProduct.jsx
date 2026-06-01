import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { createProduct } from '../api/products'
import toast from 'react-hot-toast'
import { Leaf } from 'lucide-react'

const CATEGORIES = ['Vegetables', 'Fruits', 'Grains', 'Dairy', 'Poultry', 'Livestock', 'Herbs', 'Other']
const UNITS = ['kg', 'ton', 'piece', 'dozen', 'liter', 'bag', 'crate', 'bundle']

export default function NewProduct() {
  const navigate = useNavigate()
  const [form, setForm] = useState({
    name: '', description: '', category: 'Vegetables',
    price: '', quantity: '', unit: 'kg', location: '', imageUrl: ''
  })
  const [loading, setLoading] = useState(false)

  const set = (field) => (e) => setForm(f => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    try {
      await createProduct({
        ...form,
        price: parseFloat(form.price),
        quantity: parseInt(form.quantity),
      })
      toast.success('Product listed successfully!')
      navigate('/dashboard')
    } catch (err) {
      toast.error(err.response?.data?.error || 'Failed to create product')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="max-w-2xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-6 flex items-center gap-2">
        <Leaf className="w-6 h-6 text-primary-600" /> List a Product
      </h1>

      <div className="card">
        <form onSubmit={handleSubmit} className="space-y-5">
          <div className="grid sm:grid-cols-2 gap-4">
            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-gray-700 mb-1">Product Name</label>
              <input type="text" className="input-field" placeholder="e.g. Fresh Tomatoes"
                value={form.name} onChange={set('name')} required />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
              <textarea className="input-field" rows={3} placeholder="Describe your product..."
                value={form.description} onChange={set('description')} />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Category</label>
              <select className="input-field" value={form.category} onChange={set('category')}>
                {CATEGORIES.map(c => <option key={c}>{c}</option>)}
              </select>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Location</label>
              <input type="text" className="input-field" placeholder="City, State"
                value={form.location} onChange={set('location')} required />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Price</label>
              <div className="relative">
                <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400">$</span>
                <input type="number" step="0.01" min="0.01" className="input-field pl-7"
                  placeholder="0.00" value={form.price} onChange={set('price')} required />
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Unit</label>
              <select className="input-field" value={form.unit} onChange={set('unit')}>
                {UNITS.map(u => <option key={u}>{u}</option>)}
              </select>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Quantity Available</label>
              <input type="number" min="1" className="input-field"
                placeholder="e.g. 500" value={form.quantity} onChange={set('quantity')} required />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Image URL (optional)</label>
              <input type="url" className="input-field" placeholder="https://..."
                value={form.imageUrl} onChange={set('imageUrl')} />
            </div>
          </div>

          <div className="flex gap-3 pt-2">
            <button type="submit" disabled={loading} className="btn-primary flex-1 py-2.5">
              {loading ? 'Listing...' : 'List Product'}
            </button>
            <button type="button" onClick={() => navigate(-1)} className="btn-secondary px-6">
              Cancel
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
