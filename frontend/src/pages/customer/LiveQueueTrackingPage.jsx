import { useCallback, useEffect, useState } from 'react';
import { Activity, CheckCircle2, Clock3, RefreshCw, Users } from 'lucide-react';
import { queueApi, serviceApi } from '../../api/services';
import { useWebSocket } from '../../context/WebSocketContext';
import { PublicNavbar, PublicFooter } from '../../components/PublicLayout';
import { EmptyState, formatTime, LiveIndicator, LoadingSpinner, StatCard, StatusBadge, todayIso } from '../../components/Common';

export function LiveQueueTrackingPage({ isPublic = false }) {
  const { connected, subscribe } = useWebSocket();
  const [date, setDate] = useState(todayIso());
  const [serviceId, setServiceId] = useState('');
  const [services, setServices] = useState([]);
  const [board, setBoard] = useState(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await queueApi.board(date, serviceId || undefined);
      setBoard(data);
    } finally {
      setLoading(false);
    }
  }, [date, serviceId]);

  useEffect(() => {
    serviceApi.list(false).then(setServices).catch(() => {});
  }, []);

  useEffect(() => { load(); }, [load]);

  useEffect(() => {
    const topic = serviceId ? `/topic/queue/${serviceId}/${date}` : `/topic/queue/${date}`;
    return subscribe(topic, (event) => {
      if (event?.board) setBoard(event.board);
    });
  }, [date, serviceId, subscribe]);

  const content = (
    <div className={isPublic ? 'container section' : ''}>
      <div className="page-header">
        <div>
          <h1>Live Queue Tracker</h1>
          <p>Real-time queue status powered by WebSocket updates — no manual refresh needed.</p>
        </div>
        <div className="filter-bar">
          <LiveIndicator connected={connected} />
          <select className="filter-input" value={serviceId} onChange={(e) => setServiceId(e.target.value)}>
            <option value="">All Services</option>
            {services.map((s) => (
              <option key={s.id} value={s.id}>{s.name}</option>
            ))}
          </select>
          <input className="filter-input" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
          <button type="button" className="icon-btn" onClick={load} aria-label="Refresh queue"><RefreshCw size={16} /></button>
        </div>
      </div>

      {loading && !board ? (
        <LoadingSpinner />
      ) : (
        <>
          <div className="serving-banner">
            <div>
              <small>Currently Serving</small>
              <div className="serving-number">
                {board?.currentlyServing ? `#${String(board.currentlyServing.queueNumber).padStart(3, '0')}` : '—'}
              </div>
              <div>
                {board?.currentlyServing
                  ? `${board.currentlyServing.serviceName} · ${board.currentlyServing.customerName}`
                  : 'Waiting for the next customer to be called'}
              </div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <small>Estimated Wait (Avg)</small>
              <div style={{ fontSize: 34, fontWeight: 800 }}>{board?.averageWaitMinutes ?? 0} min</div>
              <div style={{ fontSize: 12.5, opacity: 0.9 }}>{board?.waitingCount ?? 0} customer(s) waiting</div>
            </div>
          </div>

          <div className="stats-grid">
            <StatCard icon={<Users size={20} />} label="Total in Queue" value={board?.totalCount ?? 0} tone="blue" />
            <StatCard icon={<Clock3 size={20} />} label="Waiting" value={board?.waitingCount ?? 0} tone="amber" />
            <StatCard icon={<Activity size={20} />} label="Serving" value={board?.servingCount ?? 0} tone="indigo" />
            <StatCard icon={<CheckCircle2 size={20} />} label="Completed" value={board?.completedCount ?? 0} tone="green" />
          </div>

          <div className="grid-2">
            <div className="card">
              <div className="card-header">
                <h3>Up Next (Waiting)</h3>
                <span className="badge badge-waiting">{board?.waiting?.length ?? 0}</span>
              </div>
              {board?.waiting?.length ? (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr><th>Pos</th><th>Token</th><th>Service</th><th>Slot</th><th>Est. Wait</th></tr>
                    </thead>
                    <tbody>
                      {board.waiting.map((item) => (
                        <tr key={item.id}>
                          <td><strong>#{item.queuePosition || 1}</strong></td>
                          <td><span className="queue-token">#{String(item.queueNumber).padStart(3, '0')}</span></td>
                          <td>{item.serviceName}</td>
                          <td>{formatTime(item.appointmentTime)}</td>
                          <td>{item.estimatedWaitMinutes} min</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <EmptyState title="Queue is clear" description="No customers are currently waiting." />
              )}
            </div>

            <div className="card">
              <div className="card-header">
                <h3>Recently Completed &amp; Skipped</h3>
                <span className="badge badge-completed">{(board?.completed?.length ?? 0) + (board?.skipped?.length ?? 0)}</span>
              </div>
              {(board?.completed?.length || board?.skipped?.length) ? (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr><th>Token</th><th>Service</th><th>Status</th></tr>
                    </thead>
                    <tbody>
                      {[...(board.completed || []), ...(board.skipped || [])].slice(0, 10).map((item) => (
                        <tr key={item.id}>
                          <td><span className="queue-token">#{String(item.queueNumber).padStart(3, '0')}</span></td>
                          <td>{item.serviceName}</td>
                          <td><StatusBadge status={item.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <EmptyState title="No completed entries yet" description="Served customers will appear here." />
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );

  if (isPublic) {
    return (
      <div>
        <PublicNavbar />
        {content}
        <PublicFooter />
      </div>
    );
  }
  return content;
}
