const ORDER_STYLES = {
  PLACED: 'bg-amber-100 text-amber-800 border-amber-200',
  ACCEPTED: 'bg-sky-100 text-sky-800 border-sky-200',
  PREPARING: 'bg-indigo-100 text-indigo-800 border-indigo-200',
  READY: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  COLLECTED: 'bg-slate-200 text-slate-800 border-slate-300',
  CANCELLED: 'bg-rose-100 text-rose-800 border-rose-200',
};

const PAYMENT_STYLES = {
  PENDING: 'bg-orange-100 text-orange-800 border-orange-200',
  PAID: 'bg-emerald-100 text-emerald-800 border-emerald-200',
};

export function OrderStatusBadge({ status }) {
  const cls = ORDER_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${cls}`}>
      {status}
    </span>
  );
}

export function PaymentStatusBadge({ status, method }) {
  const cls = PAYMENT_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200';
  let label = 'PAYMENT PENDING';
  if (status === 'PAID') {
    label = method === 'COUNTER' ? 'PAID · COUNTER' : 'PAID · UPI';
  }
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${cls}`}>
      {label}
    </span>
  );
}
