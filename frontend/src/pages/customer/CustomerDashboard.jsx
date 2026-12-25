import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck2, CalendarPlus, CheckCircle2, Clock3, ListOrdered } from 'lucide-react';
import { appointmentApi, queueApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useWebSocket } from '../../context/WebSocketContext';
import { EmptyState, formatTime, LoadingSpinner, StatCard, StatusBadge, todayIso } from '../../components/Common';

export function CustomerDashboard() {
  const { user } = useAuth();
  const { subscribe } = useWebSocket();
  const [appointments, setAppointments] = useState([]);
  const [board, setBoard] = useState(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      const [mineRes, boardRes] = await Promise.all([
        appointmentApi.mine({ page: 0, size: 50 }),
        queueApi.board(todayIso()),
      ]);
      setAppointments(mineRes.content || []);
      setBoard(boardRes);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  useEffect(() => {
    return subscribe(`/topic/queue/${todayIso()}`, (event) => {
      if (event?.board) setBoard(event.board);
      load();
    });
  }, [subscribe, load]);

  if (loading) return <LoadingSpinner />;

  const active = appointments.filter((a) => a.status === 'WAITING' || a.status === 'SERVING');
  const completed = appointments.filter((a) => a.status === 'COMPLETED');
  const nextAppt = active[0];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Welcome, {user?.fullName?.split(' ')[0] || 'Guest'}</h1>
          <p>Track your live queue position and manage upcoming bookings.</p>
        </div>
        <div className="page-actions">
          <Link to="/queue-tracker" className="btn btn-secondary"><ListOrdered size={16} /> Live Queue</Link>
          <Link to="/book" className="btn btn-primary"><CalendarPlus size={16} /> Book Appointment</Link>
        </div>
      </div>

      {nextAppt && (
        <div className="serving-banner">
          <div>
            <small>Your Next Active Token · {nextAppt.serviceName}</small>
            <div className="serving-number">#{String(nextAppt.queueNumber).padStart(3, '0')}</div>
            <div>
              {nextAppt.status === 'SERVING'
                ? 'You are being served now! Please proceed to the desk.'
                : `Position #${nextAppt.queuePosition || 1} in queue · ${nextAppt.appointmentDate} (${formatTime(nextAppt.appointmentTime)})`}
            </div>
          </div>
          <div style={{ textAlign: 'right' }}>
            <small>{nextAppt.status === 'SERVING' ? 'Status' : 'Estimated Wait'}</small>
            <div style={{ fontSize: 32, fontWeight: 800 }}>
              {nextAppt.status === 'SERVING' ? 'NOW' : `${nextAppt.estimatedWaitMinutes} min`}
            </div>
            <Link to={`/appointments/${nextAppt.id}`} className="btn btn-sm" style={{ background: 'rgba(255,255,255,0.2)', color: '#fff', marginTop: 6 }}>
              View Details
            </Link>
          </div>
        </div>
      )}

      <div className="stats-grid">
        <StatCard icon={<CalendarCheck2 size={20} />} label="Total Bookings" value={appointments.length} tone="blue" />
        <StatCard icon={<Clock3 size={20} />} label="Active Appointments" value={active.length} tone="amber" />
        <StatCard icon={<ListOrdered size={20} />} label="Currently Serving" value={board?.currentlyServing ? `#${board.currentlyServing.queueNumber}` : '—'} tone="indigo" />
        <StatCard icon={<CheckCircle2 size={20} />} label="Completed Visits" value={completed.length} tone="green" />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2>Recent Appointments</h2>
            <p>Click any appointment to view queue details, reschedule, or cancel.</p>
          </div>
          <Link to="/my-appointments" className="btn btn-sm btn-secondary">View all</Link>
        </div>
        {appointments.length === 0 ? (
          <EmptyState
            icon={<CalendarPlus size={36} />}
            title="No appointments yet"
            description="Browse available services and book your first appointment in seconds."
            action={<Link to="/book" className="btn btn-primary">Book Appointment</Link>}
          />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Service</th>
                  <th>Date &amp; Time</th>
                  <th>Wait Est.</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {appointments.slice(0, 6).map((a) => (
                  <tr key={a.id}>
                    <td><span className="queue-token">#{String(a.queueNumber).padStart(3, '0')}</span></td>
                    <td><strong>{a.serviceName}</strong><br /><small style={{ color: '#64748b' }}>{a.referenceCode}</small></td>
                    <td>{a.appointmentDate} · {formatTime(a.appointmentTime)}</td>
                    <td>{a.status === 'WAITING' ? `${a.estimatedWaitMinutes} min` : '—'}</td>
                    <td><StatusBadge status={a.status} /></td>
                    <td><Link to={`/appointments/${a.id}`} className="btn btn-sm btn-secondary">Details</Link></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
