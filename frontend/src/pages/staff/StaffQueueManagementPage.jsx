import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Play, RefreshCw, RotateCcw, SkipForward, XCircle } from 'lucide-react';
import { queueApi, serviceApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { useWebSocket } from '../../context/WebSocketContext';
import { extractErrorMessage } from '../../api/client';
import { EmptyState, formatTime, LiveIndicator, LoadingSpinner, StatusBadge, todayIso } from '../../components/Common';

export function StaffQueueManagementPage({ title = 'Live Queue Management' }) {
  const toast = useToast();
  const { connected, subscribe } = useWebSocket();
  const [date, setDate] = useState(todayIso());
  const [serviceId, setServiceId] = useState('');
  const [services, setServices] = useState([]);
  const [board, setBoard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await queueApi.board(date, serviceId || undefined);
      setBoard(data);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [date, serviceId, toast]);

  useEffect(() => {
    serviceApi.list(true).then(setServices).catch(() => {});
  }, []);

  useEffect(() => { load(); }, [load]);

  useEffect(() => {
    const topic = serviceId ? `/topic/queue/${serviceId}/${date}` : `/topic/queue/${date}`;
    return subscribe(topic, (ev) => {
      if (ev?.board) setBoard(ev.board);
    });
  }, [date, serviceId, subscribe]);

  async function runAction(action, appointmentId, message) {
    setBusyId(appointmentId);
    try {
      await queueApi[action](appointmentId);
      toast.success(message);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }

  const allRows = [
    ...(board?.serving || []),
    ...(board?.waiting || []),
    ...(board?.skipped || []),
    ...(board?.completed || []),
    ...(board?.cancelled || []),
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>{title}</h1>
          <p>Start, complete, skip, recall, or cancel live queue entries with instant updates.</p>
        </div>
        <div className="filter-bar">
          <LiveIndicator connected={connected} />
          <select className="filter-input" value={serviceId} onChange={(e) => setServiceId(e.target.value)}>
            <option value="">All Services</option>
            {services.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
          </select>
          <input className="filter-input" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
          <button type="button" className="icon-btn" onClick={load} aria-label="Refresh"><RefreshCw size={16} /></button>
        </div>
      </div>

      {board?.currentlyServing && (
        <div className="serving-banner">
          <div>
            <small>Now Serving · {board.currentlyServing.serviceName}</small>
            <div className="serving-number">#{String(board.currentlyServing.queueNumber).padStart(3, '0')}</div>
            <div>{board.currentlyServing.customerName} ({board.currentlyServing.referenceCode})</div>
          </div>
          <div className="page-actions">
            <button
              className="btn btn-lg"
              style={{ background: '#fff', color: '#059669' }}
              disabled={busyId === board.currentlyServing.appointmentId}
              onClick={() => runAction('complete', board.currentlyServing.appointmentId, 'Service marked completed.')}
            >
              <CheckCircle2 size={18} /> Complete Service
            </button>
            <button
              className="btn btn-lg"
              style={{ background: 'rgba(255,255,255,0.18)', color: '#fff' }}
              disabled={busyId === board.currentlyServing.appointmentId}
              onClick={() => runAction('skip', board.currentlyServing.appointmentId, 'Customer skipped.')}
            >
              <SkipForward size={18} /> Skip
            </button>
          </div>
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <div>
            <h2>Queue Entries ({allRows.length})</h2>
            <p>Waiting: {board?.waitingCount ?? 0} · Serving: {board?.servingCount ?? 0} · Skipped: {board?.skippedCount ?? 0} · Completed: {board?.completedCount ?? 0}</p>
          </div>
        </div>
        {loading && !board ? (
          <LoadingSpinner />
        ) : allRows.length === 0 ? (
          <EmptyState title="No queue entries for this date" description="Appointments booked for this date will appear here automatically." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Pos</th>
                  <th>Customer</th>
                  <th>Service</th>
                  <th>Slot</th>
                  <th>Wait Est.</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {allRows.map((entry) => (
                  <tr key={entry.id}>
                    <td><span className="queue-token">#{String(entry.queueNumber).padStart(3, '0')}</span></td>
                    <td>{entry.status === 'WAITING' ? `#${entry.queuePosition || 1}` : '—'}</td>
                    <td>
                      <strong>{entry.customerName}</strong><br />
                      <small style={{ color: '#64748b' }}>{entry.email}</small>
                    </td>
                    <td>{entry.serviceName}</td>
                    <td>{formatTime(entry.appointmentTime)}</td>
                    <td>{entry.status === 'WAITING' ? `${entry.estimatedWaitMinutes} min` : '—'}</td>
                    <td><StatusBadge status={entry.status} /></td>
                    <td>
                      <div className="table-actions">
                        {entry.status === 'WAITING' && (
                          <>
                            <button className="btn btn-sm btn-primary" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('start', entry.appointmentId, `Started #${entry.queueNumber}`)}>
                              <Play size={13} /> Start
                            </button>
                            <button className="btn btn-sm btn-warning" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('skip', entry.appointmentId, `Skipped #${entry.queueNumber}`)}>
                              <SkipForward size={13} /> Skip
                            </button>
                            <button className="btn btn-sm btn-danger" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('cancel', entry.appointmentId, `Cancelled #${entry.queueNumber}`)}>
                              <XCircle size={13} />
                            </button>
                          </>
                        )}
                        {entry.status === 'SERVING' && (
                          <>
                            <button className="btn btn-sm btn-success" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('complete', entry.appointmentId, `Completed #${entry.queueNumber}`)}>
                              <CheckCircle2 size={13} /> Complete
                            </button>
                            <button className="btn btn-sm btn-warning" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('skip', entry.appointmentId, `Skipped #${entry.queueNumber}`)}>
                              <SkipForward size={13} /> Skip
                            </button>
                          </>
                        )}
                        {entry.status === 'SKIPPED' && (
                          <>
                            <button className="btn btn-sm btn-secondary" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('recall', entry.appointmentId, `Recalled #${entry.queueNumber}`)}>
                              <RotateCcw size={13} /> Recall
                            </button>
                            <button className="btn btn-sm btn-primary" disabled={busyId === entry.appointmentId}
                              onClick={() => runAction('start', entry.appointmentId, `Started #${entry.queueNumber}`)}>
                              <Play size={13} /> Start
                            </button>
                          </>
                        )}
                        {(entry.status === 'COMPLETED' || entry.status === 'CANCELLED') && (
                          <span style={{ color: '#94a3b8' }}>—</span>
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
    </div>
  );
}
