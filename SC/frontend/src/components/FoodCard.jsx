import { Plus, Minus, ShoppingBag, Ban } from 'lucide-react';

export default function FoodCard({ item, cartQty = 0, onAdd, onUpdateQty }) {
  return (
    <div className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:shadow-md">
      <div>
        <div className="mb-2 flex flex-wrap items-start justify-between gap-2">
          <div className="flex flex-wrap items-center gap-1.5">
            <span className="inline-flex rounded-full bg-orange-50 px-2.5 py-0.5 text-xs font-medium text-orange-700">
              {item.category || 'Canteen'}
            </span>
            {item.compulsoryPayment && (
              <span className="inline-flex rounded-full bg-amber-100 px-2.5 py-0.5 text-[11px] font-semibold text-amber-800">
                UPI Compulsory
              </span>
            )}
          </div>
          {item.available ? (
            <span className="inline-flex rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-medium text-emerald-700">
              Available
            </span>
          ) : (
            <span className="inline-flex items-center gap-1 rounded-full bg-rose-50 px-2.5 py-0.5 text-xs font-medium text-rose-700">
              <Ban className="h-3 w-3" />
              Unavailable
            </span>
          )}
        </div>
        <h3 className="text-lg font-semibold text-slate-900">{item.name}</h3>
        <p className="mt-1 text-sm text-slate-600 line-clamp-2">
          {item.description || 'Freshly prepared at the college canteen.'}
        </p>
      </div>

      <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
        <div>
          <span className="text-xs text-slate-500">Price</span>
          <div className="text-xl font-bold text-slate-900">
            ₹{Number(item.price).toFixed(2)}
          </div>
        </div>

        {!item.available ? (
          <button
            type="button"
            disabled
            className="cursor-not-allowed rounded-xl bg-slate-100 px-3.5 py-2 text-xs font-semibold text-slate-400"
          >
            Out of Stock
          </button>
        ) : cartQty > 0 ? (
          <div className="flex items-center gap-2 rounded-xl border border-orange-200 bg-orange-50 px-2 py-1">
            <button
              type="button"
              onClick={() => onUpdateQty(item.id, cartQty - 1)}
              className="rounded-lg p-1 text-orange-700 hover:bg-orange-100"
              aria-label="Decrease quantity"
            >
              <Minus className="h-4 w-4" />
            </button>
            <span className="min-w-[1.5rem] text-center text-sm font-bold text-orange-900">
              {cartQty}
            </span>
            <button
              type="button"
              onClick={() => onUpdateQty(item.id, cartQty + 1)}
              className="rounded-lg p-1 text-orange-700 hover:bg-orange-100"
              aria-label="Increase quantity"
            >
              <Plus className="h-4 w-4" />
            </button>
          </div>
        ) : (
          <button
            type="button"
            onClick={() => onAdd(item)}
            className="inline-flex items-center gap-1.5 rounded-xl bg-orange-600 px-3.5 py-2 text-sm font-semibold text-white transition hover:bg-orange-700"
          >
            <ShoppingBag className="h-4 w-4" />
            Add
          </button>
        )}
      </div>
    </div>
  );
}
