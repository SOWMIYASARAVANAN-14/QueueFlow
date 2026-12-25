import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarClock, XCircle } from 'lucide-react';
import { appointmentApi, serviceApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { useWebSocket } from '../../context/WebSocketContext';
import { extractErrorMessage } from '../../api/client';
import { ConfirmDialog, formatDateTime, formatTime, LoadingSpinner, Modal, StatusBadge, todayIso } from '../../components/Common';

export function AppointmentDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const toast = useToast();
  const { subscribe } = useWebSocket();
  const [appt, setAppt] = useState(null);
  const [loading, setLoading] = useState(true);
  const [cancelOpen, setCancelOpen] = useState(false);
  const [cancelReason, setCancelReason] = useState('');
  const [rescheduleOpen, setRescheduleOpen] = useState(false);
  const [newDate, setNewDate] = useState(todayIso());
  const [slots, setSlots] = useState([]);
  const [newTime, setNewTime] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const data = await appointmentApi.get(id);
      setAppt(data);
      setNewDate(data.appointmentDate);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id, toast]);

  useEffect(() => { load(); }, [load]);

  useEffect(() => {
    if (!appt?.appointmentDate) return;
    return subscribe(`/topic/queue/${appt.appointmentDate}`, () => load());
  }, [appt?.appointmentDate, subscribe, load]);

  useEffect(() => {
    if (!rescheduleOpen || !appt?.serviceId || !newDate) return;
    serviceApi.slots(appt.serviceId, newDate)
      .then((res) => setSlots(res.slots || []))
      .catch(() => setSlots([]));
  }, [rescheduleOpen, appt?.serviceId, newDate]);

  async function confirmCancel() {
    setBusy(true);
    try {
      await appointmentApi.cancel(appt.id, cancelReason);
      toast.success('Appointment cancelled.');
      setCancelOpen(false);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function confirmReschedule() {
    setBusy(true);
    try {
      await appointmentApi.reschedule(appt.id, {
        appointmentDate: newDate,
        appointmentTime: newTime || null,
      });
      toast.success('Appointment rescheduled.');
      setRescheduleOpen(false);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  if (loading) return <LoadingSpinner />;
  if (!appt) {
    return (
      <div className="card card-body">
        <p>Appointment not found.</p>
        <button className="btn btn-secondary" onClick={() => navigate(-1)}>Go back</button>
      </div>
    );
  }

  const canModify = appt.status === 'WAITING' || appt.status === 'SKIPPED';

  return (
    <div>
      <div className="page-header">
        <div>
          <button type="button" className="btn btn-ghost btn-sm" style={{ marginBottom: 8, paddingLeft: 0 }} onClick={() => navigate(-1)}>
            <ArrowLeft size={15} /> Back
          </button>
          <h1>Appointment {appt.referenceCode}</h1>
          <p>{appt.serviceName} · {appt.appointmentDate} at {formatTime(appt.appointmentTime)}</p>
        </div>
        <div className="page-actions">
          <StatusBadge status={appt.status} />
          {canModify && (
            <>
              <button className="btn btn-secondary" onClick={() => setRescheduleOpen(true)}>
                <CalendarClock size={16} /> Reschedule
              </button>
              <button className="btn btn-danger" onClick={() => setCancelOpen(true)}>
                <XCircle size={16} /> Cancel
              </button>
            </>
          )}
        </div>
      </div>

      {appt.status === 'WAITING' && (
        <div className="serving-banner">
          <div>
            <small>Your Queue Token</small>
            <div className="serving-number">#{String(appt.queueNumber).padStart(3, '0')}</div>
            <div>Position in queue: <strong>#{appt.queuePosition || 1}</strong></div>
          </div>
          <div style={{ textAlign: 'right' }}>
            <small>Estimated Wait</small>
            <div style={{ fontSize: 32, fontWeight: 800 }}>{appt.estimatedWaitMinutes} min</div>
            <div style={{ fontSize: 12.5, opacity: 0.9 }}>Updates automatically in real time</div>
          </div>
        </div>
      )}

      <div className="card">
        <div className="card-header"><h2>Booking Details</h2></div>
        <div className="card-body">
          <div className="detail-list">
            <div className="detail-item"><span>Reference Code</span><strong>{appt.referenceCode}</strong></div>
            <div className="detail-item"><span>Queue Number</span><strong>#{String(appt.queueNumber).padStart(3, '0')}</strong></div>
            <div className="detail-item"><span>Customer</span><strong>{appt.customerName}</strong></div>
            <div className="detail-item"><span>Email</span><strong>{appt.email}</strong></div>
            <div className="detail-item"><span>Phone</span><strong>{appt.phone || '—'}</strong></div>
            <div className="detail-item"><span>Service</span><strong>{appt.serviceName}</strong></div>
            <div className="detail-item"><span>Assigned Staff</span><strong>{appt.staffName || 'Any available desk'}</strong></div>
            <div className="detail-item"><span>Date &amp; Time</span><strong>{appt.appointmentDate} · {formatTime(appt.appointmentTime)}</strong></div>
            <div className="detail-item"><span>Created</span><strong>{formatDateTime(appt.createdAt)}</strong></div>
            <div className="detail-item"><span>Notes</span><strong>{appt.notes || '—'}</strong></div>
            {appt.cancellationReason && (
              <div className="detail-item"><span>Reason</span><strong>{appt.cancellationReason}</strong></div>
            )}
          </div>
        </div>
      </div>

      <ConfirmDialog
        open={cancelOpen}
        title="Cancel appointment?"
        message={`Cancel ${appt.referenceCode} (${appt.serviceName}) on ${appt.appointmentDate}?`}
        confirmLabel="Cancel Appointment"
        busy={busy}
        onCancel={() => setCancelOpen(false)}
        onConfirm={confirmCancel}
      >
        <div className="field">
          <label>Reason (optional)</label>
          <input value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} placeholder="e.g. Schedule conflict" />
        </div>
      </ConfirmDialog>

      <Modal
        open={rescheduleOpen}
        title="Reschedule Appointment"
        onClose={() => setRescheduleOpen(false)}
        footer={
          <>
            <button className="btn btn-secondary" onClick={() => setRescheduleOpen(false)}>Close</button>
            <button className="btn btn-primary" disabled={busy} onClick={confirmReschedule}>
              {busy ? 'Saving…' : 'Save New Time'}
            </button>
          </>
        }
      >
        <div className="form-grid">
          <div className="field">
            <label>New date</label>
            <input type="date" min={todayIso()} value={newDate} onChange={(e) => { setNewDate(e.target.value); setNewTime(''); }} />
          </div>
          {appt.serviceId && slots.length > 0 && (
            <div className="field">
              <label>Available time slots</label>
              <div className="slot-grid">
                {slots.map((s) => (
                  <button
                    key={s.time}
                    type="button"
                    disabled={!s.available}
                    className={`slot-btn ${newTime === s.time ? 'selected' : ''}`}
                    onClick={() => setNewTime(s.time)}
                  >
                    <span>{formatTime(s.time)}</span>
                    <small>{s.available ? `${s.remaining} left` : 'Full'}</small>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </Modal>
    </div>
  );
}
