import { useEffect, useState } from 'react';
import { RefreshCw, CheckCircle, Banknote, PackageCheck, XCircle } from 'lucide-react';
import { orderApi } from '../api/orderApi';
import { menuApi } from '../api/menuApi';
import { getErrorMessage } from '../api/client';
import { OrderStatusBadge, PaymentStatusBadge } from '../components/StatusBadge';
import ErrorBanner from '../components/ErrorBanner';

export default function StaffOrders() {
  const [orders, setOrders] = useState([]);
  const [menu, setMenu] = useState([]);
  const [includeCompleted, setIncludeCompleted] = useState(false);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');

  const loadData = async () => {
    setError('');
    try {
      const [orderData, menuData] = await Promise.all([
        orderApi.getStaffOrders(includeCompleted),
        menuApi.listActive(),
      ]);
      setOrders(orderData);
      setMenu(menuData);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
    const timer = setInterval(loadData, 15000);
    return () => clearInterval(timer);
  }, [includeCompleted]);

  const runAction = async (orderId, fn) => {
    setBusyId(orderId);
    setError('');
    try {
      await fn();
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  const toggleItemAvailability = async (item) => {
    try {
      await menuApi.setAvailability(item.id, !item.available);
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Staff Order Fulfillment Queue</h1>
          <p className="mt-1 text-sm text-slate-600">
            Process incoming orders, record counter payments, and confirm student collection.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700">
            <input
              type="checkbox"
              checked={includeCompleted}
              onChange={(e) => setIncludeCompleted(e.target.checked)}
              className="rounded text-orange-600"
            />
            Show Collected / Cancelled
          </label>
          <button
            type="button"
            onClick={loadData}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <RefreshCw className="h-4 w-4" />
            Refresh
          </button>
        </div>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          {loading ? (
            <div className="h-48 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          ) : orders.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center text-slate-500">
              No orders in this queue.
            </div>
          ) : (
            orders.map((order) => (
              <div
                key={order.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-bold text-slate-900">
                        Order ID: {order.orderNumber}
                      </span>
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-600">
                        #{order.id}
                      </span>
                      <OrderStatusBadge status={order.status} />
                      <PaymentStatusBadge
                        status={order.paymentStatus}
                        method={order.payment?.method}
                      />
                    </div>
                    <p className="mt-1 text-xs text-slate-500">
                      Ordered by: <span className="font-medium text-slate-700">{order.studentName}</span> ({order.studentEmail}) ·{' '}
                      {new Date(order.createdAt).toLocaleString()}
                    </p>
                  </div>
                  <div className="text-right text-lg font-bold text-slate-900">
                    ₹{Number(order.totalAmount).toFixed(2)}
                  </div>
                </div>

                <div className="my-3 space-y-1 text-sm">
                  {order.items.map((it) => (
                    <div key={it.id} className="flex justify-between text-slate-700">
                      <span>
                        {it.itemNameSnapshot} × {it.quantity}
                      </span>
                      <span>₹{Number(it.lineTotal).toFixed(2)}</span>
                    </div>
                  ))}
                </div>

                {order.payment?.upiTransactionId && (
                  <p className="mb-2 text-xs font-medium text-emerald-700">
                    UPI Paid · Ref: <span className="font-mono">{order.payment.upiTransactionId}</span>
                    {order.payment.upiVpa ? ` (${order.payment.upiVpa})` : ''}
                  </p>
                )}

                {order.payment?.receivedByName && (
                  <p className="mb-3 text-xs text-emerald-700">
                    Counter payment received by {order.payment.receivedByName} at{' '}
                    {new Date(order.payment.receivedAt).toLocaleTimeString()}
                  </p>
                )}

                <div className="flex flex-wrap gap-2 pt-2">
                  {order.status === 'PLACED' && (
                    <>
                      <button
                        type="button"
                        disabled={busyId === order.id}
                        onClick={() =>
                          runAction(order.id, () => orderApi.updateStatus(order.id, 'ACCEPTED'))
                        }
                        className="inline-flex items-center gap-1 rounded-xl bg-sky-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-sky-700 disabled:opacity-50"
                      >
                        <CheckCircle className="h-3.5 w-3.5" />
                        Accept Order
                      </button>
                      <button
                        type="button"
                        disabled={busyId === order.id}
                        onClick={() =>
                          runAction(order.id, () => orderApi.updateStatus(order.id, 'CANCELLED'))
                        }
                        className="inline-flex items-center gap-1 rounded-xl border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 disabled:opacity-50"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        Cancel
                      </button>
                    </>
                  )}

                  {order.status === 'ACCEPTED' && (
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() =>
                        runAction(order.id, () => orderApi.updateStatus(order.id, 'PREPARING'))
                      }
                      className="rounded-xl bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                    >
                      Start Preparing
                    </button>
                  )}

                  {order.status === 'PREPARING' && (
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() =>
                        runAction(order.id, () => orderApi.updateStatus(order.id, 'READY'))
                      }
                      className="rounded-xl bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
                    >
                      Mark Ready for Pickup
                    </button>
                  )}

                  {order.status !== 'CANCELLED' &&
                    order.status !== 'COLLECTED' &&
                    order.paymentStatus === 'PENDING' && (
                      <button
                        type="button"
                        disabled={busyId === order.id}
                        onClick={() =>
                          runAction(order.id, () => orderApi.recordPayment(order.id))
                        }
                        className="inline-flex items-center gap-1 rounded-xl bg-amber-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-amber-700 disabled:opacity-50"
                      >
                        <Banknote className="h-3.5 w-3.5" />
                        Record Counter Payment
                      </button>
                    )}

                  {order.status === 'READY' && order.paymentStatus === 'PAID' && (
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() =>
                        runAction(order.id, () => orderApi.confirmCollection(order.id))
                      }
                      className="inline-flex items-center gap-1 rounded-xl bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
                    >
                      <PackageCheck className="h-3.5 w-3.5" />
                      Confirm Collection
                    </button>
                  )}
                </div>
              </div>
            ))
          )}
        </div>

        <div className="h-fit rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">Quick Stock Toggle</h2>
          <p className="mt-1 text-xs text-slate-500">
            Mark items out-of-stock immediately when kitchen supply runs out.
          </p>
          <div className="mt-4 space-y-2.5">
            {menu.map((item) => (
              <div
                key={item.id}
                className="flex items-center justify-between rounded-xl border border-slate-100 px-3 py-2"
              >
                <div>
                  <div className="text-sm font-medium text-slate-800">{item.name}</div>
                  <div className="text-xs text-slate-500">₹{Number(item.price).toFixed(2)}</div>
                </div>
                <button
                  type="button"
                  onClick={() => toggleItemAvailability(item)}
                  className={`rounded-lg px-2.5 py-1 text-xs font-semibold ${
                    item.available
                      ? 'bg-emerald-100 text-emerald-800 hover:bg-emerald-200'
                      : 'bg-rose-100 text-rose-800 hover:bg-rose-200'
                  }`}
                >
                  {item.available ? 'Available' : 'Out of Stock'}
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
