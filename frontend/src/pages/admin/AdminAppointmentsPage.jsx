import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck2, RefreshCw, XCircle } from 'lucide-react';
import { appointmentApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { ConfirmDialog, EmptyState, formatTime, LoadingSpinner, StatusBadge } from '../../components/Common';

export function AdminAppointmentsPage({ title = 'Appointment Management' }) {
  const toast = useToast();
  const [date, setDate] = useState('');
  const [status, setStatus] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0, page: 0 });
  const [loading, setLoading] = useState(true);
  const [cancelTarget, setCancelTarget] = useState(null);
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await appointmentApi.search({
        date: date || undefined,
        status: status || undefined,
        search: search || undefined,
        page,
        size: 15,
      });
      setData(res);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [date, status, search, page, toast]);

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

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>{title}</h1>
          <p>Filter, inspect, and manage appointments across all services.</p>
        </div>
        <div className="filter-bar">
          <input className="filter-input" placeholder="Search name, email, ref…" value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
          <input className="filter-input" type="date" value={date}
            onChange={(e) => { setDate(e.target.value); setPage(0); }} />
          <select className="filter-input" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All Statuses</option>
            <option value="WAITING">Waiting</option>
            <option value="SERVING">Serving</option>
            <option value="COMPLETED">Completed</option>
            <option value="SKIPPED">Skipped</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
          <button className="icon-btn" onClick={load} aria-label="Refresh"><RefreshCw size={16} /></button>
        </div>
      </div>

      <div className="card">
        {loading ? (
          <LoadingSpinner />
        ) : data.content.length === 0 ? (
          <EmptyState icon={<CalendarCheck2 size={34} />} title="No matching appointments" description="Try clearing or adjusting your filters." />
        ) : (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Token</th>
                    <th>Reference</th>
                    <th>Customer</th>
                    <th>Service</th>
                    <th>Date &amp; Time</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((a) => (
                    <tr key={a.id}>
                      <td><span className="queue-token">#{String(a.queueNumber).padStart(3, '0')}</span></td>
                      <td><strong>{a.referenceCode}</strong></td>
                      <td><strong>{a.customerName}</strong><br /><small style={{ color: '#64748b' }}>{a.email}</small></td>
                      <td>{a.serviceName}</td>
                      <td>{a.appointmentDate} · {formatTime(a.appointmentTime)}</td>
                      <td><StatusBadge status={a.status} /></td>
                      <td>
                        <div className="table-actions">
                          <Link to={`/appointments/${a.id}`} className="btn btn-sm btn-secondary">View</Link>
                          {(a.status === 'WAITING' || a.status === 'SKIPPED') && (
                            <button className="btn btn-sm btn-danger" onClick={() => setCancelTarget(a)}>
                              <XCircle size={13} /> Cancel
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="pagination">
              <span>Showing {data.content.length} of {data.totalElements} appointments</span>
              <div className="table-actions">
                <button className="btn btn-sm btn-secondary" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Prev</button>
                <span>Page {page + 1} of {Math.max(1, data.totalPages)}</span>
                <button className="btn btn-sm btn-secondary" disabled={data.last} onClick={() => setPage((p) => p + 1)}>Next</button>
              </div>
            </div>
          </>
        )}
      </div>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel appointment?"
        message={cancelTarget ? `Cancel ${cancelTarget.referenceCode} for ${cancelTarget.customerName}?` : ''}
        confirmLabel="Cancel Appointment"
        busy={busy}
        onCancel={() => { setCancelTarget(null); setReason(''); }}
        onConfirm={confirmCancel}
      >
        <div className="field">
          <label>Reason (optional)</label>
          <input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Administrative reason" />
        </div>
      </ConfirmDialog>
    </div>
  );
}
