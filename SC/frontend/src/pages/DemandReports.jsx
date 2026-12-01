import { useEffect, useState } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
} from 'recharts';
import { Info, TrendingUp, Calendar, BarChart3 } from 'lucide-react';
import { predictionApi } from '../api/predictionApi';
import { getErrorMessage } from '../api/client';
import ErrorBanner from '../components/ErrorBanner';

export default function DemandReports() {
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);

  const [tab, setTab] = useState('DAILY');
  const [targetDate, setTargetDate] = useState(tomorrow);
  const [weekStart, setWeekStart] = useState('');
  const [runData, setRunData] = useState(null);
  const [evalData, setEvalData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadTab = async (selectedTab = tab) => {
    setLoading(true);
    setError('');
    try {
      if (selectedTab === 'DAILY') {
        setRunData(await predictionApi.getDaily(targetDate));
      } else if (selectedTab === 'WEEKLY') {
        setRunData(await predictionApi.getWeekly(weekStart || undefined));
      } else {
        setEvalData(await predictionApi.evaluate());
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTab(tab);
  }, [tab]);

  const chartItems =
    tab === 'MAE'
      ? (evalData?.items || []).filter((i) => i.predictedQuantity !== null)
      : (runData?.items || []).filter((i) => i.predictedQuantity !== null);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <div className="mb-5 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Demand Prediction & Evaluation</h1>
          <p className="mt-1 text-sm text-slate-600">
            Historical-average baseline forecasts for daily and weekly canteen prep planning.
          </p>
        </div>

        <div className="flex rounded-xl border border-slate-200 bg-white p-1">
          {[
            { id: 'DAILY', label: 'Daily Forecast', icon: Calendar },
            { id: 'WEEKLY', label: 'Weekly Forecast', icon: TrendingUp },
            { id: 'MAE', label: 'Held-out MAE', icon: BarChart3 },
          ].map((t) => {
            const Icon = t.icon;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                  tab === t.id
                    ? 'bg-orange-600 text-white'
                    : 'text-slate-600 hover:bg-slate-100'
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                {t.label}
              </button>
            );
          })}
        </div>
      </div>

      <div className="mb-5 flex items-start gap-2.5 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 text-xs text-amber-900">
        <Info className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
        <span>
          <strong>Decision-support estimates only — not guaranteed demand.</strong> Forecasts use
          completed (COLLECTED &amp; PAID) historical orders and exclude cancelled orders. Items
          with fewer than 2 comparable historical periods display{' '}
          <code className="rounded bg-amber-100 px-1 py-0.5 font-semibold">insufficient data</code>.
        </span>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {tab !== 'MAE' && (
        <div className="mb-6 flex flex-wrap items-end gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
          {tab === 'DAILY' ? (
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">
                Target Date (comparable weekday history)
              </label>
              <input
                type="date"
                value={targetDate}
                onChange={(e) => setTargetDate(e.target.value)}
                className="rounded-xl border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
          ) : (
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">
                Target Week Start (optional, defaults to next Monday)
              </label>
              <input
                type="date"
                value={weekStart}
                onChange={(e) => setWeekStart(e.target.value)}
                className="rounded-xl border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
          )}
          <button
            type="button"
            onClick={() => loadTab(tab)}
            className="rounded-xl bg-orange-600 px-4 py-2 text-xs font-semibold text-white hover:bg-orange-700"
          >
            Generate Forecast
          </button>

          {runData && (
            <div className="ml-auto text-right text-xs text-slate-500">
              <div>
                Period: <strong className="text-slate-800">{runData.periodStart}</strong> to{' '}
                <strong className="text-slate-800">{runData.periodEnd}</strong>
              </div>
              <div>
                Method: {runData.method} ({runData.modelVersion})
              </div>
            </div>
          )}
        </div>
      )}

      {loading ? (
        <div className="h-64 animate-pulse rounded-2xl border border-slate-200 bg-white" />
      ) : tab === 'MAE' && evalData ? (
        <div className="space-y-6">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-500">
                Evaluated Week
              </div>
              <div className="mt-1 text-lg font-bold text-slate-900">
                {evalData.evaluatedPeriodStart} → {evalData.evaluatedPeriodEnd}
              </div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-500">
                Overall MAE (Units)
              </div>
              <div className="mt-1 text-2xl font-bold text-orange-600">
                {evalData.overallMae !== null ? evalData.overallMae : 'N/A'}
              </div>
              <div className="text-xs text-slate-500">
                Across {evalData.evaluatedItemCount} items with prior history
              </div>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="text-xs font-semibold uppercase text-slate-500">
                Overall MAPE (%)
              </div>
              <div className="mt-1 text-2xl font-bold text-slate-900">
                {evalData.overallMape !== null ? `${evalData.overallMape}%` : 'N/A'}
              </div>
              <div className="text-xs text-slate-500">Non-zero actual periods</div>
            </div>
          </div>

          {chartItems.length > 0 && (
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="mb-4 text-base font-bold text-slate-900">
                Predicted vs. Actual Weekly Demand (Last Completed Week)
              </h2>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartItems}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="itemName" tick={{ fontSize: 10 }} interval={0} angle={-15} textAnchor="end" height={60} />
                    <YAxis tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Legend />
                    <Bar dataKey="predictedQuantity" name="Predicted" fill="#f97316" />
                    <Bar dataKey="actualQuantity" name="Actual" fill="#0ea5e9" />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}

          <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Food Item</th>
                  <th className="px-4 py-3">Predicted</th>
                  <th className="px-4 py-3">Actual</th>
                  <th className="px-4 py-3">Absolute Error</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {evalData.items.map((row) => (
                  <tr key={row.foodItemId}>
                    <td className="px-4 py-3 font-medium text-slate-900">{row.itemName}</td>
                    <td className="px-4 py-3">
                      {row.predictedQuantity !== null ? row.predictedQuantity : '—'}
                    </td>
                    <td className="px-4 py-3">{row.actualQuantity}</td>
                    <td className="px-4 py-3 font-semibold">
                      {row.absoluteError !== null ? row.absoluteError : '—'}
                    </td>
                    <td className="px-4 py-3">
                      <StatusPill status={row.statusMessage} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : runData ? (
        <div className="space-y-6">
          {chartItems.length > 0 && (
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="mb-4 text-base font-bold text-slate-900">
                Estimated Units per Menu Item ({runData.horizon})
              </h2>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartItems}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="itemName" tick={{ fontSize: 10 }} interval={0} angle={-15} textAnchor="end" height={60} />
                    <YAxis tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="predictedQuantity" name="Estimated Units" fill="#ea580c" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}

          <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Item</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Estimated Qty</th>
                  <th className="px-4 py-3">Historical Range</th>
                  <th className="px-4 py-3">Periods Used</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {runData.items.map((item) => (
                  <tr key={item.foodItemId}>
                    <td className="px-4 py-3 font-semibold text-slate-900">{item.itemName}</td>
                    <td className="px-4 py-3 text-slate-600">{item.category}</td>
                    <td className="px-4 py-3 text-base font-bold text-slate-900">
                      {item.predictedQuantity !== null ? item.predictedQuantity : '—'}
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      {item.lowerBound !== null ? `${item.lowerBound} – ${item.upperBound}` : '—'}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{item.periodsUsed}</td>
                    <td className="px-4 py-3">
                      <StatusPill status={item.statusMessage} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : null}
    </div>
  );
}

function StatusPill({ status }) {
  const isOk = status === 'OK';
  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
        isOk ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'
      }`}
    >
      {status}
    </span>
  );
}
