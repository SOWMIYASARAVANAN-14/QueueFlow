import { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import { notificationApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { EmptyState, formatDateTime, LoadingSpinner } from '../../components/Common';

export function NotificationsPage() {
  const toast = useToast();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await notificationApi.list({ page: 0, size: 50 });
      setItems(res.content || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => { load(); }, [load]);

  async function markRead(id) {
    try {
      await notificationApi.markRead(id);
      setItems((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }

  async function markAll() {
    try {
      await notificationApi.markAllRead();
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      toast.success('All notifications marked as read.');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Notifications</h1>
          <p>Booking confirmations, reminders, and real-time queue turn alerts.</p>
        </div>
        {items.some((n) => !n.read) && (
          <button type="button" className="btn btn-secondary" onClick={markAll}>
            <CheckCheck size={16} /> Mark all read
          </button>
        )}
      </div>

      <div className="card">
        {loading ? (
          <LoadingSpinner />
        ) : items.length === 0 ? (
          <EmptyState
            icon={<Bell size={34} />}
            title="No notifications yet"
            description="You will see appointment confirmations and queue updates here."
          />
        ) : (
          items.map((n) => (
            <div key={n.id} className={`notif-item ${n.read ? '' : 'unread'}`}>
              <div className="stat-icon blue" style={{ width: 38, height: 38 }}>
                <Bell size={17} />
              </div>
              <div style={{ flex: 1, minWidth: 0 }}>
                <strong>{n.title}</strong>
                <p>{n.message}</p>
                <small>{formatDateTime(n.createdAt)} · {n.channel}</small>
              </div>
              {!n.read && (
                <button type="button" className="btn btn-sm btn-secondary" onClick={() => markRead(n.id)}>
                  Mark read
                </button>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
