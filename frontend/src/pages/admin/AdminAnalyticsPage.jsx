import { useEffect, useState } from 'react';
import {
  Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis
} from 'recharts';
import { analyticsApi } from '../../api/services';
import { LoadingSpinner, todayIso } from '../../components/Common';

export function AdminAnalyticsPage() {
  const [date, setDate] = useState(todayIso());
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    analyticsApi.report(date)
      .then(setReport)
      .finally(() => setLoading(false));
  }, [date]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Analytics &amp; Reports</h1>
          <p>Live operational metrics derived directly from PostgreSQL appointment and queue history.</p>
        </div>
        <input className="filter-input" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div className="form-grid" style={{ gap: 20 }}>
          <div className="card">
            <div className="card-header">
              <h2>Service Volume Breakdown (Last 7 Days)</h2>
            </div>
            <div className="card-body" style={{ height: 320 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={report?.byService || []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e5eaf2" />
                  <XAxis dataKey="serviceName" tick={{ fontSize: 11, fill: '#64748b' }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#64748b' }} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="waiting" fill="#d97706" name="Waiting" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="completed" fill="#059669" name="Completed" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="cancelled" fill="#dc2626" name="Cancelled" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="card">
            <div className="card-header"><h2>Service Metrics Table</h2></div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Service</th><th>Total</th><th>Waiting</th><th>Completed</th><th>Cancelled</th></tr>
                </thead>
                <tbody>
                  {(report?.byService || []).map((row) => (
                    <tr key={row.serviceName}>
                      <td><strong>{row.serviceName}</strong></td>
                      <td>{row.total}</td>
                      <td>{row.waiting}</td>
                      <td>{row.completed}</td>
                      <td>{row.cancelled}</td>
                    </tr>
                  ))}
                  {(!report?.byService || report.byService.length === 0) && (
                    <tr><td colSpan={5} style={{ textAlign: 'center', padding: 28 }}>No appointment records in the selected 7-day window.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
