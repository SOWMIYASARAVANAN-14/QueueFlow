import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity, Briefcase, CalendarCheck2, CheckCircle2, Clock3, Timer, Users, XCircle
} from 'lucide-react';
import {
  Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis,
  Area, AreaChart
} from 'recharts';
import { analyticsApi } from '../../api/services';
import { useWebSocket } from '../../context/WebSocketContext';
import { LoadingSpinner, StatCard, todayIso } from '../../components/Common';

export function AdminDashboard() {
  const { subscribe } = useWebSocket();
  const [date, setDate] = useState(todayIso());
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      const data = await analyticsApi.report(date);
      setReport(data);
    } finally {
      setLoading(false);
    }
  }, [date]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => subscribe(`/topic/queue/${date}`, () => load()), [date, subscribe, load]);

  if (loading && !report) return <LoadingSpinner />;

  const s = report?.summary;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Admin Dashboard</h1>
          <p>Real-time overview of appointments, queues, staff, and service performance.</p>
        </div>
        <div className="filter-bar">
          <input className="filter-input" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
          <Link to="/admin/analytics" className="btn btn-secondary">Full Analytics</Link>
        </div>
      </div>

      <div className="stats-grid">
        <StatCard icon={<CalendarCheck2 size={20} />} label="Total Appointments (All Time)" value={s?.totalAllTime ?? 0} sub={`${s?.total ?? 0} on ${date}`} tone="blue" />
        <StatCard icon={<Clock3 size={20} />} label="Waiting Customers" value={s?.waiting ?? 0} tone="amber" />
        <StatCard icon={<Activity size={20} />} label="Currently Serving" value={s?.serving ?? 0} tone="indigo" />
        <StatCard icon={<CheckCircle2 size={20} />} label="Completed Today" value={s?.completed ?? 0} tone="green" />
        <StatCard icon={<XCircle size={20} />} label="Cancelled" value={s?.cancelled ?? 0} tone="red" />
        <StatCard icon={<Timer size={20} />} label="Avg. Wait Time" value={`${s?.averageWaitMinutes ?? 0}m`} tone="slate" />
        <StatCard icon={<Users size={20} />} label="Users / Staff" value={`${s?.totalUsers ?? 0} / ${s?.totalStaff ?? 0}`} tone="blue" />
        <StatCard icon={<Briefcase size={20} />} label="Active Services" value={s?.activeServices ?? 0} tone="green" />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h2>Peak Appointment Hours</h2>
              <p>Distribution across the past 7 days</p>
            </div>
          </div>
          <div className="card-body" style={{ height: 280 }}>
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={report?.peakHours || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5eaf2" />
                <XAxis dataKey="hour" tick={{ fontSize: 11, fill: '#64748b' }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#64748b' }} />
                <Tooltip />
                <Bar dataKey="count" fill="#2563eb" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2>7-Day Appointment Trend</h2>
              <p>Total vs completed appointments</p>
            </div>
          </div>
          <div className="card-body" style={{ height: 280 }}>
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={report?.lastSevenDays || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5eaf2" />
                <XAxis dataKey="date" tick={{ fontSize: 11, fill: '#64748b' }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#64748b' }} />
                <Tooltip />
                <Area type="monotone" dataKey="total" stroke="#2563eb" fill="#dbeafe" strokeWidth={2} />
                <Area type="monotone" dataKey="completed" stroke="#059669" fill="#d1fae5" strokeWidth={2} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
    </div>
  );
}
