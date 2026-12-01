import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Trash2,
  Plus,
  Minus,
  ShoppingBag,
  CheckCircle2,
  Smartphone,
  Copy,
  Check,
  Sparkles,
  ExternalLink,
  Receipt,
  Banknote,
  AlertCircle,
} from 'lucide-react';
import { useCart } from '../context/CartContext';
import { menuApi } from '../api/menuApi';
import { orderApi } from '../api/orderApi';
import { getErrorMessage } from '../api/client';
import ErrorBanner from '../components/ErrorBanner';

const CANTEEN_UPI_ID = 'smartcanteen@upi';

export default function Cart() {
  const { items, updateQuantity, removeItem, clearCart, syncWithMenu, subtotal } = useCart();
  const [paymentMethod, setPaymentMethod] = useState('UPI');
  const [upiTransactionId, setUpiTransactionId] = useState('');
  const [upiVpa, setUpiVpa] = useState('');
  const [copiedUpi, setCopiedUpi] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [confirmedOrder, setConfirmedOrder] = useState(null);
  const idempotencyKeyRef = useRef(crypto.randomUUID());

  // Keep cart flags synchronized with Admin menu settings
  useEffect(() => {
    if (items.length === 0) return;
    menuApi
      .listActive()
      .then((fresh) => syncWithMenu(fresh))
      .catch(() => {});
  }, []);

  const compulsoryItems = items.filter((i) => i.compulsoryPayment);
  const requiresCompulsoryUpi = compulsoryItems.length > 0;
  const effectiveMethod = requiresCompulsoryUpi ? 'UPI' : paymentMethod;

  const upiDeepLink = `upi://pay?pa=${encodeURIComponent(
    CANTEEN_UPI_ID
  )}&pn=${encodeURIComponent('Smart Canteen')}&am=${subtotal.toFixed(2)}&cu=INR`;

  const copyUpiId = async () => {
    try {
      await navigator.clipboard.writeText(CANTEEN_UPI_ID);
      setCopiedUpi(true);
      setTimeout(() => setCopiedUpi(false), 1800);
    } catch {
      // Clipboard API unavailable
    }
  };

  const simulateDemoUpi = () => {
    const rand = Math.floor(100000 + Math.random() * 900000);
    setUpiTransactionId(`UTR${Date.now().toString().slice(-6)}${rand}`);
    if (!upiVpa.trim()) {
      setUpiVpa('student@okicici');
    }
    setError('');
  };

  const handleCheckout = async (e) => {
    e.preventDefault();
    if (items.length === 0 || submitting) return;

    const trimmedUtr = upiTransactionId.trim();
    if (effectiveMethod === 'UPI' && trimmedUtr.length < 6) {
      setError('Enter a valid UPI Transaction ID / UTR (at least 6 characters).');
      return;
    }

    setError('');
    setSubmitting(true);

    try {
      const latestMenu = await menuApi.listActive();
      syncWithMenu(latestMenu);
      const menuMap = new Map(latestMenu.map((m) => [m.id, m]));
      const unavailableItem = items.find((ci) => {
        const fresh = menuMap.get(ci.foodItemId);
        return !fresh || !fresh.available;
      });
      if (unavailableItem) {
        setError(
          `"${unavailableItem.name}" is currently unavailable. Please remove it before placing your order.`
        );
        setSubmitting(false);
        return;
      }

      const nowRequiresUpi = items.some((ci) => Boolean(menuMap.get(ci.foodItemId)?.compulsoryPayment));
      const finalMethod = nowRequiresUpi ? 'UPI' : effectiveMethod;
      if (finalMethod === 'UPI' && trimmedUtr.length < 6) {
        setPaymentMethod('UPI');
        setError('UPI payment is compulsory for items in your cart. Please enter a UTR.');
        setSubmitting(false);
        return;
      }

      const payloadItems = items.map((i) => ({
        foodItemId: i.foodItemId,
        quantity: i.quantity,
      }));
      const created = await orderApi.placeOrder(
        {
          items: payloadItems,
          paymentMethod: finalMethod,
          upiTransactionId: finalMethod === 'UPI' ? trimmedUtr : undefined,
          upiVpa: finalMethod === 'UPI' ? upiVpa.trim() : undefined,
        },
        idempotencyKeyRef.current
      );
      idempotencyKeyRef.current = crypto.randomUUID();
      clearCart();
      setConfirmedOrder(created);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (confirmedOrder) {
    const isUpi = confirmedOrder.payment?.method === 'UPI';
    return (
      <div className="mx-auto max-w-2xl px-4 py-10 sm:px-6">
        <div className="rounded-3xl border border-emerald-200 bg-white p-8 shadow-lg">
          <div className="flex flex-col items-center text-center">
            <div className="mb-3 flex h-14 w-14 items-center justify-center rounded-full bg-emerald-100 text-emerald-700">
              <CheckCircle2 className="h-8 w-8" />
            </div>
            <h1 className="text-2xl font-bold text-slate-900">
              {isUpi ? 'Order Placed & UPI Payment Verified' : 'Order Placed (Pay at Counter)'}
            </h1>
            <p className="mt-1 text-sm text-slate-600">
              Show your generated Order ID below at the canteen counter when collecting your food.
            </p>
          </div>

          <div className="mt-6 rounded-2xl border border-orange-200 bg-orange-50 p-5 text-center">
            <div className="text-xs font-semibold uppercase tracking-wider text-orange-700">
              Generated Order ID
            </div>
            <div className="mt-1 text-2xl font-extrabold tracking-tight text-slate-900">
              {confirmedOrder.orderNumber}
            </div>
            <div className="mt-1 text-xs font-medium text-slate-600">
              Reference #{confirmedOrder.id} · Status: {confirmedOrder.status}
            </div>
          </div>

          <div className="mt-5 space-y-2 rounded-2xl border border-slate-200 bg-slate-50 p-4 text-sm">
            <div className="flex justify-between">
              <span className="text-slate-600">Payment Method</span>
              <span className="font-semibold text-emerald-700">
                {confirmedOrder.payment?.method} ({confirmedOrder.paymentStatus})
              </span>
            </div>
            {confirmedOrder.payment?.upiTransactionId && (
              <div className="flex justify-between">
                <span className="text-slate-600">UPI Transaction ID (UTR)</span>
                <span className="font-mono font-semibold text-slate-900">
                  {confirmedOrder.payment.upiTransactionId}
                </span>
              </div>
            )}
            <div className="flex justify-between border-t border-slate-200 pt-2">
              <span className="font-semibold text-slate-800">
                {isUpi ? 'Total Paid' : 'Amount Due at Counter'}
              </span>
              <span className="text-base font-bold text-slate-900">
                ₹{Number(confirmedOrder.totalAmount).toFixed(2)}
              </span>
            </div>
          </div>

          <div className="mt-5 space-y-1.5 text-sm">
            {confirmedOrder.items.map((it) => (
              <div key={it.id} className="flex justify-between text-slate-700">
                <span>
                  {it.itemNameSnapshot} × {it.quantity}
                </span>
                <span>₹{Number(it.lineTotal).toFixed(2)}</span>
              </div>
            ))}
          </div>

          <div className="mt-7 flex flex-wrap gap-3">
            <Link
              to="/my-orders"
              className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-orange-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-orange-700"
            >
              <Receipt className="h-4 w-4" />
              Track Live Order
            </Link>
            <Link
              to="/menu"
              className="inline-flex flex-1 items-center justify-center rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              Back to Menu
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Your Cart &amp; Checkout</h1>
          <p className="mt-1 text-sm text-slate-600">
            Review items and complete payment to generate your canteen Order ID.
          </p>
        </div>
        <Link to="/menu" className="text-sm font-semibold text-orange-600 hover:underline">
          + Add more items
        </Link>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <ShoppingBag className="mx-auto mb-3 h-10 w-10 text-slate-300" />
          <p className="text-base font-medium text-slate-700">Your cart is empty</p>
          <p className="mt-1 text-sm text-slate-500">
            Browse today&apos;s menu to add snacks, meals, or beverages.
          </p>
          <Link
            to="/menu"
            className="mt-5 inline-flex items-center rounded-xl bg-orange-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-orange-700"
          >
            Browse Menu
          </Link>
        </div>
      ) : (
        <div className="grid gap-6 lg:grid-cols-5">
          <div className="space-y-3 lg:col-span-3">
            {items.map((item) => (
              <div
                key={item.foodItemId}
                className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-semibold text-slate-900">{item.name}</h3>
                    {item.compulsoryPayment && (
                      <span className="rounded-full bg-amber-100 px-2 py-0.5 text-[10px] font-semibold text-amber-800">
                        UPI Compulsory
                      </span>
                    )}
                  </div>
                  <p className="text-sm text-slate-500">
                    ₹{Number(item.price).toFixed(2)} each
                  </p>
                </div>

                <div className="flex items-center gap-4">
                  <div className="flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-2 py-1">
                    <button
                      type="button"
                      onClick={() => updateQuantity(item.foodItemId, item.quantity - 1)}
                      className="rounded p-1 text-slate-600 hover:bg-slate-200"
                    >
                      <Minus className="h-4 w-4" />
                    </button>
                    <span className="min-w-[1.5rem] text-center text-sm font-bold">
                      {item.quantity}
                    </span>
                    <button
                      type="button"
                      onClick={() => updateQuantity(item.foodItemId, item.quantity + 1)}
                      className="rounded p-1 text-slate-600 hover:bg-slate-200"
                    >
                      <Plus className="h-4 w-4" />
                    </button>
                  </div>

                  <div className="min-w-[4.5rem] text-right font-bold text-slate-900">
                    ₹{(item.price * item.quantity).toFixed(2)}
                  </div>

                  <button
                    type="button"
                    onClick={() => removeItem(item.foodItemId)}
                    className="rounded-lg p-1.5 text-rose-600 hover:bg-rose-50"
                    aria-label="Remove item"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          <form
            onSubmit={handleCheckout}
            className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2"
          >
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">Checkout &amp; Payment</h2>
              {effectiveMethod === 'UPI' ? (
                <Smartphone className="h-5 w-5 text-orange-600" />
              ) : (
                <Banknote className="h-5 w-5 text-emerald-600" />
              )}
            </div>

            <div className="mt-4 space-y-2 border-b border-slate-100 pb-4 text-sm">
              <div className="flex justify-between text-slate-600">
                <span>Payable Total</span>
                <span className="text-base font-bold text-slate-900">₹{subtotal.toFixed(2)}</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Pickup</span>
                <span className="font-medium text-slate-800">Canteen Counter</span>
              </div>
            </div>

            {requiresCompulsoryUpi ? (
              <div className="mt-4 flex items-start gap-2 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
                <span>
                  <strong>UPI payment is compulsory</strong> because your cart includes{' '}
                  {compulsoryItems.map((c) => c.name).join(', ')}.
                </span>
              </div>
            ) : (
              <div className="mt-4">
                <label className="mb-1.5 block text-xs font-semibold text-slate-600">
                  Choose Payment Option
                </label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setPaymentMethod('UPI')}
                    className={`rounded-xl border px-3 py-2 text-xs font-semibold transition ${
                      effectiveMethod === 'UPI'
                        ? 'border-orange-500 bg-orange-50 text-orange-800'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    Pay Now (UPI)
                  </button>
                  <button
                    type="button"
                    onClick={() => setPaymentMethod('COUNTER')}
                    className={`rounded-xl border px-3 py-2 text-xs font-semibold transition ${
                      effectiveMethod === 'COUNTER'
                        ? 'border-orange-500 bg-orange-50 text-orange-800'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    Pay at Counter
                  </button>
                </div>
              </div>
            )}

            {effectiveMethod === 'UPI' ? (
              <>
                <div className="mt-4 rounded-xl border border-orange-200 bg-orange-50/70 p-3.5 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-700">Canteen UPI ID:</span>
                    <button
                      type="button"
                      onClick={copyUpiId}
                      className="inline-flex items-center gap-1 font-mono font-bold text-orange-700 hover:underline"
                    >
                      {CANTEEN_UPI_ID}
                      {copiedUpi ? (
                        <Check className="h-3.5 w-3.5" />
                      ) : (
                        <Copy className="h-3.5 w-3.5" />
                      )}
                    </button>
                  </div>
                  <div className="mt-2 flex items-center justify-between gap-2">
                    <a
                      href={upiDeepLink}
                      className="inline-flex items-center gap-1 font-semibold text-sky-700 hover:underline"
                    >
                      <ExternalLink className="h-3.5 w-3.5" />
                      Open UPI App
                    </a>
                    <button
                      type="button"
                      onClick={simulateDemoUpi}
                      className="inline-flex items-center gap-1 rounded-lg bg-white px-2.5 py-1 font-semibold text-orange-700 shadow-sm ring-1 ring-orange-200 hover:bg-orange-100"
                    >
                      <Sparkles className="h-3.5 w-3.5" />
                      Demo UPI Pay
                    </button>
                  </div>
                </div>

                <div className="mt-4 space-y-3">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-700">
                      UPI Transaction ID / UTR <span className="text-rose-600">*</span>
                    </label>
                    <input
                      type="text"
                      required
                      minLength={6}
                      maxLength={50}
                      pattern="[A-Za-z0-9_-]+"
                      value={upiTransactionId}
                      onChange={(e) => setUpiTransactionId(e.target.value)}
                      placeholder="e.g. UTR433612345678"
                      className="w-full rounded-xl border border-slate-300 px-3 py-2 font-mono text-sm outline-none focus:border-orange-500 focus:ring-2 focus:ring-orange-100"
                    />
                  </div>

                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">
                      Your UPI ID (Optional)
                    </label>
                    <input
                      type="text"
                      maxLength={100}
                      value={upiVpa}
                      onChange={(e) => setUpiVpa(e.target.value)}
                      placeholder="e.g. student@okicici"
                      className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm outline-none focus:border-orange-500 focus:ring-2 focus:ring-orange-100"
                    />
                  </div>
                </div>
              </>
            ) : (
              <div className="mt-4 rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
                All items in your cart allow counter payment. Pay at the canteen counter when your
                Order ID is called.
              </div>
            )}

            <button
              type="submit"
              disabled={
                submitting ||
                (effectiveMethod === 'UPI' && upiTransactionId.trim().length < 6)
              }
              className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-orange-600 px-4 py-3 text-sm font-semibold text-white transition hover:bg-orange-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <CheckCircle2 className="h-4 w-4" />
              {submitting
                ? 'Placing Order...'
                : effectiveMethod === 'UPI'
                ? 'Pay via UPI & Place Order'
                : 'Place Order (Pay at Counter)'}
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
