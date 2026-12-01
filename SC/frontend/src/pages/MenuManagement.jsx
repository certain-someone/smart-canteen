import { useEffect, useState } from 'react';
import { Plus, Pencil, PowerOff, RotateCcw } from 'lucide-react';
import { menuApi } from '../api/menuApi';
import { getErrorMessage } from '../api/client';
import ErrorBanner from '../components/ErrorBanner';

const EMPTY_FORM = {
  name: '',
  description: '',
  category: 'Snacks',
  price: '',
  available: true,
  compulsoryPayment: false,
};

export default function MenuManagement() {
  const [items, setItems] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const loadMenu = async () => {
    setLoading(true);
    setError('');
    try {
      setItems(await menuApi.listAllAdmin());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMenu();
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      const payload = {
        ...form,
        price: Number(form.price),
      };
      if (editingId) {
        await menuApi.update(editingId, payload);
      } else {
        await menuApi.create(payload);
      }
      setForm(EMPTY_FORM);
      setEditingId(null);
      await loadMenu();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const startEdit = (item) => {
    setEditingId(item.id);
    setForm({
      name: item.name,
      description: item.description || '',
      category: item.category || 'Snacks',
      price: String(item.price),
      available: item.available,
      compulsoryPayment: Boolean(item.compulsoryPayment),
    });
  };

  const toggleAvailability = async (item) => {
    try {
      await menuApi.setAvailability(item.id, !item.available);
      await loadMenu();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const toggleCompulsoryPayment = async (item) => {
    try {
      await menuApi.setCompulsoryPayment(item.id, !item.compulsoryPayment);
      await loadMenu();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleDeactivateOrReactivate = async (item) => {
    try {
      if (item.active) {
        await menuApi.deactivate(item.id);
      } else {
        await menuApi.reactivate(item.id);
      }
      await loadMenu();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-slate-900">Menu Management</h1>
        <p className="mt-1 text-sm text-slate-600">
          Add, update, toggle availability, configure compulsory UPI prepay items, or
          soft-deactivate items.
        </p>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      <div className="grid gap-6 lg:grid-cols-3">
        <form
          onSubmit={handleSubmit}
          className="h-fit rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
        >
          <h2 className="mb-4 text-base font-bold text-slate-900">
            {editingId ? 'Edit Menu Item' : 'Add New Menu Item'}
          </h2>
          <div className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Item Name</label>
              <input
                type="text"
                required
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                placeholder="e.g. Vada Pav"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Category</label>
                <input
                  type="text"
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Price (₹)</label>
                <input
                  type="number"
                  min="1"
                  step="0.50"
                  required
                  value={form.price}
                  onChange={(e) => setForm({ ...form, price: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">
                Description
              </label>
              <textarea
                rows={2}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
              <input
                type="checkbox"
                checked={form.available}
                onChange={(e) => setForm({ ...form, available: e.target.checked })}
              />
              Available for ordering immediately
            </label>

            <label className="flex items-center gap-2 text-xs font-medium text-amber-800">
              <input
                type="checkbox"
                checked={form.compulsoryPayment}
                onChange={(e) => setForm({ ...form, compulsoryPayment: e.target.checked })}
              />
              Compulsory UPI Payment at order
            </label>

            <div className="flex gap-2 pt-2">
              <button
                type="submit"
                disabled={saving}
                className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700 disabled:opacity-50"
              >
                <Plus className="h-4 w-4" />
                {saving ? 'Saving...' : editingId ? 'Update Item' : 'Add Item'}
              </button>
              {editingId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingId(null);
                    setForm(EMPTY_FORM);
                  }}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600"
                >
                  Cancel
                </button>
              )}
            </div>
          </div>
        </form>

        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm lg:col-span-2">
          {loading ? (
            <div className="p-8 text-center text-sm text-slate-500">Loading menu...</div>
          ) : (
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Item</th>
                  <th className="px-4 py-3">Price</th>
                  <th className="px-4 py-3">Availability</th>
                  <th className="px-4 py-3">Payment Rule</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {items.map((item) => (
                  <tr key={item.id} className={!item.active ? 'bg-slate-50/70 opacity-65' : ''}>
                    <td className="px-4 py-3">
                      <div className="font-semibold text-slate-900">{item.name}</div>
                      <div className="text-xs text-slate-500">{item.category}</div>
                    </td>
                    <td className="px-4 py-3 font-medium">₹{Number(item.price).toFixed(2)}</td>
                    <td className="px-4 py-3">
                      <button
                        type="button"
                        disabled={!item.active}
                        onClick={() => toggleAvailability(item)}
                        className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          item.available
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-rose-100 text-rose-800'
                        }`}
                      >
                        {item.available ? 'Available' : 'Unavailable'}
                      </button>
                    </td>
                    <td className="px-4 py-3">
                      <button
                        type="button"
                        disabled={!item.active}
                        onClick={() => toggleCompulsoryPayment(item)}
                        className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          item.compulsoryPayment
                            ? 'bg-amber-100 text-amber-800 hover:bg-amber-200'
                            : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                        }`}
                        title="Click to toggle compulsory UPI payment"
                      >
                        {item.compulsoryPayment ? 'UPI Compulsory' : 'UPI / Counter'}
                      </button>
                    </td>
                    <td className="px-4 py-3">
                      <span className="text-xs font-semibold text-slate-600">
                        {item.active ? 'Active' : 'Deactivated'}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <div className="inline-flex gap-1.5">
                        <button
                          type="button"
                          onClick={() => startEdit(item)}
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100"
                          title="Edit"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeactivateOrReactivate(item)}
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100"
                          title={item.active ? 'Soft-deactivate' : 'Reactivate'}
                        >
                          {item.active ? (
                            <PowerOff className="h-3.5 w-3.5 text-rose-600" />
                          ) : (
                            <RotateCcw className="h-3.5 w-3.5 text-emerald-600" />
                          )}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
