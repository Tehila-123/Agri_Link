import { Link } from 'react-router-dom'
import { Leaf, Zap, MessageSquare, ShieldCheck, TrendingUp, Users } from 'lucide-react'

const features = [
  { icon: Zap, title: 'Real-Time Updates', desc: 'Live product feed with instant price and quantity updates via WebSockets.' },
  { icon: MessageSquare, title: 'Direct Chat', desc: 'Farmers and buyers communicate instantly without middlemen.' },
  { icon: ShieldCheck, title: 'Secure Transactions', desc: 'JWT-secured accounts with offer and order management.' },
  { icon: TrendingUp, title: 'Market Insights', desc: 'Track offers, orders, and revenue from your personal dashboard.' },
  { icon: Users, title: 'Direct Connection', desc: 'Cut out the middleman — farmers earn more, buyers pay less.' },
  { icon: Leaf, title: 'Fresh Produce', desc: 'Source directly from local farms for the freshest agricultural products.' },
]

export default function Home() {
  return (
    <div className="min-h-screen">
      {/* Hero */}
      <section className="bg-gradient-to-br from-primary-700 via-primary-600 to-primary-500 text-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-24 text-center">
          <div className="flex justify-center mb-6">
            <span className="flex items-center gap-2 bg-white/20 text-white text-sm font-medium px-4 py-1.5 rounded-full">
              <Zap className="w-4 h-4" /> Real-time marketplace
            </span>
          </div>
          <h1 className="text-5xl md:text-6xl font-bold mb-6 leading-tight">
            Farm Fresh,<br />
            <span className="text-primary-200">Delivered Direct</span>
          </h1>
          <p className="text-xl text-primary-100 max-w-2xl mx-auto mb-10">
            AgriLink connects farmers directly with buyers in real time. List products, negotiate offers, and track orders — all in one place.
          </p>
          <div className="flex flex-col sm:flex-row gap-4 justify-center">
            <Link to="/register" className="bg-white text-primary-700 hover:bg-primary-50 font-semibold py-3 px-8 rounded-xl transition-colors text-lg">
              Get Started Free
            </Link>
            <Link to="/marketplace" className="bg-primary-800/50 hover:bg-primary-800/70 text-white font-semibold py-3 px-8 rounded-xl transition-colors text-lg border border-white/30">
              Browse Marketplace
            </Link>
          </div>
        </div>
      </section>

      {/* Stats */}
      <section className="bg-white border-b border-gray-100">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
          <div className="grid grid-cols-2 md:grid-cols-4 gap-8 text-center">
            {[
              { label: 'Active Farmers', value: '2,400+' },
              { label: 'Products Listed', value: '18,000+' },
              { label: 'Orders Completed', value: '95,000+' },
              { label: 'Avg. Response Time', value: '< 2 min' },
            ].map(stat => (
              <div key={stat.label}>
                <div className="text-3xl font-bold text-primary-700">{stat.value}</div>
                <div className="text-gray-500 text-sm mt-1">{stat.label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Features */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
        <div className="text-center mb-14">
          <h2 className="text-3xl font-bold text-gray-900 mb-4">Everything you need to trade smarter</h2>
          <p className="text-gray-500 max-w-xl mx-auto">Built on reactive technology for instant, reliable communication between farmers and buyers.</p>
        </div>
        <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-8">
          {features.map(({ icon: Icon, title, desc }) => (
            <div key={title} className="card hover:shadow-md transition-shadow">
              <div className="w-12 h-12 bg-primary-100 rounded-xl flex items-center justify-center mb-4">
                <Icon className="w-6 h-6 text-primary-600" />
              </div>
              <h3 className="font-semibold text-gray-900 mb-2">{title}</h3>
              <p className="text-gray-500 text-sm">{desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* CTA */}
      <section className="bg-primary-50 border-t border-primary-100">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 text-center">
          <h2 className="text-3xl font-bold text-gray-900 mb-4">Ready to grow your business?</h2>
          <p className="text-gray-500 mb-8">Join thousands of farmers and buyers already using AgriLink.</p>
          <div className="flex flex-col sm:flex-row gap-4 justify-center">
            <Link to="/register" className="btn-primary py-3 px-8 text-base">
              Register as Farmer
            </Link>
            <Link to="/register" className="btn-secondary py-3 px-8 text-base">
              Register as Buyer
            </Link>
          </div>
        </div>
      </section>
    </div>
  )
}
