import { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { RefreshCw, XCircle, CheckCircle2, Clock } from 'lucide-react';
import { orderApi } from '../api/orderApi';
import { getErrorMessage } from '../api/client';
import { OrderStatusBadge, PaymentStatusBadge } from '../components/StatusBadge';
import ErrorBanner from '../components/ErrorBanner';

const STEPS = ['PLACED', 'ACCEPTED', 'PREPARING', 'READY', 'COLLECTED'];

export default function MyOrders() {
  const location = useLocation();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [successBanner, setSuccessBanner] = useState(
    location.state?.orderSuccess ? 'Order placed! Pay at the counter when your order is ready.' : ''
  );
  const [cancellingId, setCancellingId] = useState(null);

  const loadOrders = async () => {
    setError('');
    try {
      const data = await orderApi.getMyOrders();
      setOrders(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOrders();
    const timer = setInterval(loadOrders, 15000);
    return () => clearInterval(timer);
  }, []);

  const handleCancel = async (orderId) => {
    setCancellingId(orderId);
    setError('');
    try {
      await orderApi.cancelOrder(orderId);
      await loadOrders();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setCancellingId(null);
    }
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">My Orders & Live Tracker</h1>
          <p className="mt-1 text-sm text-slate-600">
            Track preparation progress in real time and review past orders.
          </p>
        </div>
        <button
          type="button"
          onClick={loadOrders}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className="h-4 w-4" />
          Refresh
        </button>
      </div>

      {successBanner && (
        <div className="mb-4 flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          <span className="flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
            {successBanner}
          </span>
          <button
            type="button"
            onClick={() => setSuccessBanner('')}
            className="text-xs font-semibold underline"
          >
            Dismiss
          </button>
        </div>
      )}

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading ? (
        <div className="space-y-4">
          {[1, 2].map((n) => (
            <div key={n} className="h-40 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          ))}
        </div>
      ) : orders.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center text-slate-500">
          You have not placed any orders yet.
        </div>
      ) : (
        <div className="space-y-5">
          {orders.map((order) => {
            const activeStepIdx = STEPS.indexOf(order.status);
            return (
              <div
                key={order.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-base font-bold text-slate-900">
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
                    <p className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-3.5 w-3.5" />
                        Placed: {new Date(order.createdAt).toLocaleString()}
                      </span>
                      {order.payment?.upiTransactionId && (
                        <span className="font-mono text-emerald-700">
                          · UPI Ref: {order.payment.upiTransactionId}
                        </span>
                      )}
                    </p>
                  </div>

                  <div className="text-right">
                    <div className="text-lg font-bold text-slate-900">
                      ₹{Number(order.totalAmount).toFixed(2)}
                    </div>
                    {order.status === 'PLACED' && (
                      <button
                        type="button"
                        disabled={cancellingId === order.id}
                        onClick={() => handleCancel(order.id)}
                        className="mt-1 inline-flex items-center gap-1 rounded-lg border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-100 disabled:opacity-50"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        {cancellingId === order.id ? 'Cancelling...' : 'Cancel Order'}
                      </button>
                    )}
                  </div>
                </div>

                {order.status !== 'CANCELLED' && (
                  <div className="my-4 grid grid-cols-5 gap-2">
                    {STEPS.map((step, idx) => {
                      const done = idx <= activeStepIdx;
                      return (
                        <div key={step} className="text-center">
                          <div
                            className={`h-2 rounded-full ${
                              done ? 'bg-orange-500' : 'bg-slate-200'
                            }`}
                          />
                          <span
                            className={`mt-1 block text-[10px] font-semibold ${
                              done ? 'text-orange-700' : 'text-slate-400'
                            }`}
                          >
                            {step}
                          </span>
                        </div>
                      );
                    })}
                  </div>
                )}

                <div className="mt-3 space-y-1.5 text-sm">
                  {order.items.map((item) => (
                    <div key={item.id} className="flex justify-between text-slate-700">
                      <span>
                        {item.itemNameSnapshot} × {item.quantity}{' '}
                        <span className="text-xs text-slate-400">
                          (@ ₹{Number(item.unitPriceSnapshot).toFixed(2)})
                        </span>
                      </span>
                      <span className="font-medium">
                        ₹{Number(item.lineTotal).toFixed(2)}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
