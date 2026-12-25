import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck2, CalendarPlus, XCircle } from 'lucide-react';
import { appointmentApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { ConfirmDialog, EmptyState, formatTime, LoadingSpinner, StatusBadge } from '../../components/Common';

export function MyAppointmentsPage() {
  const toast = useToast();
  const [tab, setTab] = useState('upcoming');
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [cancelTarget, setCancelTarget] = useState(null);
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await appointmentApi.mine({ page: 0, size: 100 });
      setItems(res.content || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => { load(); }, [load]);

  async function confirmCancel() {
    if (!cancelTarget) return;
    setBusy(true);
    try {
      await appointmentApi.cancel(cancelTarget.id, reason);
      toast.success('Appointment cancelled.');
      setCancelTarget(null);
      setReason('');
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  const upcoming = items.filter((a) => a.status === 'WAITING' || a.status === 'SERVING');
  const history = items.filter((a) => a.status === 'COMPLETED' || a.status === 'CANCELLED' || a.status === 'SKIPPED');
  const visible = tab === 'upcoming' ? upcoming : history;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>My Appointments</h1>
          <p>View upcoming bookings, queue positions, and past appointment history.</p>
        </div>
        <Link to="/book" className="btn btn-primary"><CalendarPlus size={16} /> Book New</Link>
      </div>

      <div className="card">
        <div className="card-header">
          <div className="filter-bar">
            <button type="button" className={`btn btn-sm ${tab === 'upcoming' ? 'btn-primary' : 'btn-secondary'}`} onClick={() => setTab('upcoming')}>
              Upcoming ({upcoming.length})
            </button>
            <button type="button" className={`btn btn-sm ${tab === 'history' ? 'btn-primary' : 'btn-secondary'}`} onClick={() => setTab('history')}>
              History ({history.length})
            </button>
          </div>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : visible.length === 0 ? (
          <EmptyState
            icon={<CalendarCheck2 size={34} />}
            title={tab === 'upcoming' ? 'No upcoming appointments' : 'No appointment history yet'}
            description={tab === 'upcoming' ? 'Book an appointment to join the queue.' : 'Completed and cancelled appointments will appear here.'}
            action={tab === 'upcoming' ? <Link to="/book" className="btn btn-primary">Book Appointment</Link> : null}
          />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Queue</th>
                  <th>Reference</th>
                  <th>Service</th>
                  <th>Date &amp; Time</th>
                  <th>Position / Wait</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {visible.map((a) => (
                  <tr key={a.id}>
                    <td><span className="queue-token">#{String(a.queueNumber).padStart(3, '0')}</span></td>
                    <td><strong>{a.referenceCode}</strong></td>
                    <td>{a.serviceName}</td>
                    <td>{a.appointmentDate} · {formatTime(a.appointmentTime)}</td>
                    <td>{a.status === 'WAITING' ? `#${a.queuePosition || 1} (${a.estimatedWaitMinutes} min)` : '—'}</td>
                    <td><StatusBadge status={a.status} /></td>
                    <td>
                      <div className="table-actions">
                        <Link to={`/appointments/${a.id}`} className="btn btn-sm btn-secondary">Details</Link>
                        {a.status === 'WAITING' && (
                          <button type="button" className="btn btn-sm btn-danger" onClick={() => setCancelTarget(a)}>
                            <XCircle size={14} /> Cancel
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel appointment?"
        message={cancelTarget ? `Are you sure you want to cancel ${cancelTarget.referenceCode} (${cancelTarget.serviceName})?` : ''}
        confirmLabel="Yes, Cancel"
        busy={busy}
        onCancel={() => { setCancelTarget(null); setReason(''); }}
        onConfirm={confirmCancel}
      >
        <div className="field">
          <label>Reason (optional)</label>
          <input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Optional cancellation reason" />
        </div>
      </ConfirmDialog>
    </div>
  );
}
