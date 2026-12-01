import { useEffect, useState } from 'react';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { IndianRupee, ShoppingBag, CheckCircle2, Clock } from 'lucide-react';
import { adminApi } from '../api/adminApi';
import { getErrorMessage } from '../api/client';
import ErrorBanner from '../components/ErrorBanner';

export default function AdminDashboard() {
  const today = new Date().toISOString().slice(0, 10);
  const thirtyAgo = new Date(Date.now() - 29 * 86400000).toISOString().slice(0, 10);

  const [fromDate, setFromDate] = useState(thirtyAgo);
  const [toDate, setToDate] = useState(today);
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadReport = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getReports(fromDate, toDate);
      setReport(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport();
  }, []);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Admin Sales & Order Dashboard</h1>
          <p className="mt-1 text-sm text-slate-600">
            Counter-paid revenue, order status distribution, and top-selling items.
          </p>
        </div>

        <div className="flex flex-wrap items-end gap-2 rounded-2xl border border-slate-200 bg-white p-3">
          <div>
            <label className="block text-[11px] font-semibold text-slate-500">From</label>
            <input
              type="date"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs"
            />
          </div>
          <div>
            <label className="block text-[11px] font-semibold text-slate-500">To</label>
            <input
              type="date"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs"
            />
          </div>
          <button
            type="button"
            onClick={loadReport}
            className="rounded-xl bg-orange-600 px-4 py-1.5 text-xs font-semibold text-white hover:bg-orange-700"
          >
            Apply Range
          </button>
        </div>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading || !report ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="h-28 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          ))}
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <KpiCard
              icon={<IndianRupee className="h-5 w-5 text-emerald-600" />}
              label="Counter Paid Revenue"
              value={`₹${Number(report.paidRevenue).toFixed(2)}`}
              sub={`Pending counter: ₹${Number(report.pendingCounterAmount).toFixed(2)}`}
            />
            <KpiCard
              icon={<ShoppingBag className="h-5 w-5 text-orange-600" />}
              label="Total Orders"
              value={report.totalOrders}
              sub={`${report.cancelledOrders} cancelled`}
            />
            <KpiCard
              icon={<CheckCircle2 className="h-5 w-5 text-sky-600" />}
              label="Collected Orders"
              value={report.collectedOrders}
              sub="Completed & handed over"
            />
            <KpiCard
              icon={<Clock className="h-5 w-5 text-amber-600" />}
              label="Active Queue"
              value={report.activeOrders}
              sub="Placed / Preparing / Ready"
            />
          </div>

          <div className="mt-6 grid gap-6 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="mb-4 text-base font-bold text-slate-900">
                Daily Counter Revenue (₹)
              </h2>
              {report.dailySales.length === 0 ? (
                <p className="py-12 text-center text-sm text-slate-500">
                  No paid orders in this date range.
                </p>
              ) : (
                <div className="h-72">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={report.dailySales}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                      <YAxis tick={{ fontSize: 11 }} />
                      <Tooltip />
                      <Area
                        type="monotone"
                        dataKey="revenue"
                        stroke="#ea580c"
                        fill="#ffedd5"
                        name="Revenue (₹)"
                      />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              )}
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="mb-4 text-base font-bold text-slate-900">
                Top Ordered Items (Units Sold)
              </h2>
              {report.topItems.length === 0 ? (
                <p className="py-12 text-center text-sm text-slate-500">
                  No completed item sales in this range.
                </p>
              ) : (
                <div className="h-72">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={report.topItems} layout="vertical" margin={{ left: 30 }}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis type="number" tick={{ fontSize: 11 }} />
                      <YAxis
                        dataKey="itemName"
                        type="category"
                        width={120}
                        tick={{ fontSize: 11 }}
                      />
                      <Tooltip />
                      <Bar dataKey="quantitySold" fill="#f97316" name="Units Sold" radius={[0, 6, 6, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );
}

function KpiCard({ icon, label, value, sub }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">
          {label}
        </span>
        {icon}
      </div>
      <div className="mt-2 text-2xl font-bold text-slate-900">{value}</div>
      <div className="mt-1 text-xs text-slate-500">{sub}</div>
    </div>
  );
}
