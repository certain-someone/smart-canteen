import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, ShoppingCart, RefreshCw } from 'lucide-react';
import { menuApi } from '../api/menuApi';
import { getErrorMessage } from '../api/client';
import { useCart } from '../context/CartContext';
import FoodCard from '../components/FoodCard';
import ErrorBanner from '../components/ErrorBanner';

export default function StudentMenu() {
  const { items: cartItems, addItem, updateQuantity, totalCount, subtotal } = useCart();
  const [menu, setMenu] = useState([]);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('All');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchMenu = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await menuApi.listActive();
      setMenu(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMenu();
  }, []);

  const categories = useMemo(() => {
    const cats = Array.from(new Set(menu.map((m) => m.category || 'General')));
    return ['All', ...cats];
  }, [menu]);

  const filtered = useMemo(() => {
    return menu.filter((item) => {
      const matchesCat = category === 'All' || (item.category || 'General') === category;
      const q = search.trim().toLowerCase();
      const matchesSearch =
        !q ||
        item.name.toLowerCase().includes(q) ||
        (item.description && item.description.toLowerCase().includes(q));
      return matchesCat && matchesSearch;
    });
  }, [menu, category, search]);

  const cartQtyMap = useMemo(() => {
    const map = new Map();
    cartItems.forEach((ci) => map.set(ci.foodItemId, ci.quantity));
    return map;
  }, [cartItems]);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Today&apos;s Canteen Menu</h1>
          <p className="mt-1 text-sm text-slate-600">
            Items marked <strong>UPI Compulsory</strong> require upfront UPI payment; others
            support UPI or counter payment.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={fetchMenu}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <RefreshCw className="h-4 w-4" />
            Refresh
          </button>
          {totalCount > 0 && (
            <Link
              to="/cart"
              className="inline-flex items-center gap-2 rounded-xl bg-orange-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-orange-700"
            >
              <ShoppingCart className="h-4 w-4" />
              Cart ({totalCount}) · ₹{subtotal.toFixed(2)}
            </Link>
          )}
        </div>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative w-full sm:max-w-xs">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search samosa, dosa, chai..."
            className="w-full rounded-xl border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm outline-none focus:border-orange-500 focus:ring-2 focus:ring-orange-100"
          />
        </div>

        <div className="flex flex-wrap gap-2">
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setCategory(cat)}
              className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                category === cat
                  ? 'bg-orange-600 text-white'
                  : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3, 4, 5, 6].map((n) => (
            <div key={n} className="h-48 animate-pulse rounded-2xl border border-slate-200 bg-white p-5" />
          ))}
        </div>
      ) : filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center text-slate-500">
          No menu items match your filter.
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((item) => (
            <FoodCard
              key={item.id}
              item={item}
              cartQty={cartQtyMap.get(item.id) || 0}
              onAdd={addItem}
              onUpdateQty={updateQuantity}
            />
          ))}
        </div>
      )}
    </div>
  );
}
