import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, CheckCircle2, Clock3, ListOrdered, Play, SkipForward, Users } from 'lucide-react';
import { analyticsApi, queueApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useWebSocket } from '../../context/WebSocketContext';
import { extractErrorMessage } from '../../api/client';
import { EmptyState, formatTime, LoadingSpinner, StatCard, StatusBadge, todayIso } from '../../components/Common';

export function StaffDashboard() {
  const { user } = useAuth();
  const toast = useToast();
  const { subscribe } = useWebSocket();
  const [summary, setSummary] = useState(null);
  const [board, setBoard] = useState(null);
  const [loading, setLoading] = useState(true);
  const date = todayIso();

  const load = useCallback(async () => {
    try {
      const [s, b] = await Promise.all([analyticsApi.dashboard(date), queueApi.board(date)]);
      setSummary(s);
      setBoard(b);
    } finally {
      setLoading(false);
    }
  }, [date]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => subscribe(`/topic/queue/${date}`, (ev) => {
    if (ev?.board) setBoard(ev.board);
    analyticsApi.dashboard(date).then(setSummary).catch(() => {});
  }), [date, subscribe]);

  async function act(action, appointmentId, label) {
    try {
      await queueApi[action](appointmentId);
      toast.success(label);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Staff Operations Desk</h1>
          <p>Good day, {user?.fullName}. Manage live service flow and assigned appointments.</p>
        </div>
        <Link to="/staff/queue" className="btn btn-primary"><ListOrdered size={16} /> Open Full Queue Desk</Link>
      </div>

      <div className="stats-grid">
        <StatCard icon={<Users size={20} />} label="Today's Appointments" value={summary?.total ?? 0} tone="blue" />
        <StatCard icon={<Clock3 size={20} />} label="Waiting" value={summary?.waiting ?? 0} tone="amber" />
        <StatCard icon={<Activity size={20} />} label="Currently Serving" value={summary?.serving ?? 0} tone="indigo" />
        <StatCard icon={<CheckCircle2 size={20} />} label="Completed" value={summary?.completed ?? 0} tone="green" />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2>Now Serving</h2>
            <span className="badge badge-serving">{board?.serving?.length ?? 0} active</span>
          </div>
          <div className="card-body">
            {board?.serving?.length ? board.serving.map((item) => (
              <div key={item.id} className="hero-preview-row" style={{ marginTop: 0, marginBottom: 10 }}>
                <div>
                  <span className="queue-token">#{String(item.queueNumber).padStart(3, '0')}</span>{' '}
                  <strong>{item.customerName}</strong>
                  <div style={{ fontSize: 12, color: '#64748b', marginTop: 4 }}>{item.serviceName}</div>
                </div>
                <div className="table-actions">
                  <button className="btn btn-sm btn-success" onClick={() => act('complete', item.appointmentId, `Completed #${item.queueNumber}`)}>
                    <CheckCircle2 size={14} /> Complete
                  </button>
                  <button className="btn btn-sm btn-warning" onClick={() => act('skip', item.appointmentId, `Skipped #${item.queueNumber}`)}>
                    <SkipForward size={14} /> Skip
                  </button>
                </div>
              </div>
            )) : (
              <EmptyState title="Desk is idle" description="Start serving the next waiting customer from the right panel." />
            )}
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h2>Next in Queue</h2>
            <span className="badge badge-waiting">{board?.waiting?.length ?? 0} waiting</span>
          </div>
          <div className="card-body">
            {board?.waiting?.length ? board.waiting.slice(0, 5).map((item) => (
              <div key={item.id} className="hero-preview-row" style={{ marginTop: 0, marginBottom: 10 }}>
                <div>
                  <span className="queue-token">#{String(item.queueNumber).padStart(3, '0')}</span>{' '}
                  <strong>{item.customerName}</strong>
                  <div style={{ fontSize: 12, color: '#64748b', marginTop: 4 }}>
                    {item.serviceName} · {formatTime(item.appointmentTime)}
                  </div>
                </div>
                <button className="btn btn-sm btn-primary" onClick={() => act('start', item.appointmentId, `Now serving #${item.queueNumber}`)}>
                  <Play size={14} /> Start
                </button>
              </div>
            )) : (
              <EmptyState title="No waiting customers" description="New bookings will appear automatically in real time." />
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
