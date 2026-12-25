import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { CalendarPlus, CheckCircle2, Clock } from 'lucide-react';
import { appointmentApi, serviceApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../api/client';
import { formatTime, LoadingSpinner, todayIso } from '../../components/Common';

export function BookAppointmentPage() {
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [params] = useSearchParams();

  const [services, setServices] = useState([]);
  const [serviceId, setServiceId] = useState(params.get('serviceId') || '');
  const [date, setDate] = useState(todayIso());
  const [slots, setSlots] = useState([]);
  const [selectedTime, setSelectedTime] = useState('');
  const [phone, setPhone] = useState(user?.phone || '');
  const [notes, setNotes] = useState('');
  const [customerName, setCustomerName] = useState('');
  const [email, setEmail] = useState('');
  const [loadingServices, setLoadingServices] = useState(true);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    serviceApi.list(false)
      .then((data) => {
        setServices(data);
        if (!serviceId && data.length > 0) setServiceId(String(data[0].id));
      })
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoadingServices(false));
  }, []);

  useEffect(() => {
    if (!serviceId || !date) return;
    setLoadingSlots(true);
    setSelectedTime('');
    serviceApi.slots(serviceId, date)
      .then((res) => setSlots(res.slots || []))
      .catch(() => setSlots([]))
      .finally(() => setLoadingSlots(false));
  }, [serviceId, date]);

  const selectedService = services.find((s) => String(s.id) === String(serviceId));

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    if (!serviceId) return setError('Please select a service.');
    if (!date) return setError('Please choose an appointment date.');

    setSubmitting(true);
    try {
      const payload = {
        serviceId: Number(serviceId),
        appointmentDate: date,
        appointmentTime: selectedTime || null,
        phone: phone.trim() || null,
        notes: notes.trim() || null,
      };
      if (user?.role !== 'CUSTOMER') {
        payload.customerName = customerName.trim();
        payload.email = email.trim();
      }
      const created = await appointmentApi.create(payload);
      toast.success(`Booked! Reference ${created.referenceCode} · Queue #${String(created.queueNumber).padStart(3, '0')}`);
      navigate(`/appointments/${created.id}`);
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to book appointment.'));
    } finally {
      setSubmitting(false);
    }
  }

  if (loadingServices) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Book an Appointment</h1>
          <p>Choose your service, date, and preferred time slot to receive an instant queue token.</p>
        </div>
      </div>

      <div className="grid-main-side">
        <div className="card">
          <div className="card-header"><h2>Appointment Details</h2></div>
          <div className="card-body">
            {error && <div className="alert alert-error" role="alert">{error}</div>}
            <form className="form-grid" onSubmit={handleSubmit}>
              <div className="form-row">
                <div className="field">
                  <label htmlFor="book-service">Service</label>
                  <select id="book-service" required value={serviceId} onChange={(e) => setServiceId(e.target.value)}>
                    <option value="">Select service</option>
                    {services.map((s) => (
                      <option key={s.id} value={s.id}>{s.name} ({s.category})</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="book-date">Date</label>
                  <input id="book-date" type="date" required min={todayIso()} value={date} onChange={(e) => setDate(e.target.value)} />
                </div>
              </div>

              {user?.role !== 'CUSTOMER' && (
                <div className="form-row">
                  <div className="field">
                    <label>Customer name</label>
                    <input required placeholder="Priya Kumar" value={customerName} onChange={(e) => setCustomerName(e.target.value)} />
                  </div>
                  <div className="field">
                    <label>Customer email</label>
                    <input required type="email" placeholder="priya@example.com" value={email} onChange={(e) => setEmail(e.target.value)} />
                  </div>
                </div>
              )}

              <div className="field">
                <label>Available Time Slots {selectedTime && <span style={{ color: 'var(--primary)' }}>· Selected {formatTime(selectedTime)}</span>}</label>
                {loadingSlots ? (
                  <LoadingSpinner text="Loading available slots…" />
                ) : slots.length === 0 ? (
                  <div className="alert alert-info">No scheduled slots on this date (e.g., Sunday). Choose another date or submit without a slot for walk-in queue.</div>
                ) : (
                  <div className="slot-grid">
                    {slots.map((s) => (
                      <button
                        key={s.time}
                        type="button"
                        disabled={!s.available}
                        className={`slot-btn ${selectedTime === s.time ? 'selected' : ''}`}
                        onClick={() => setSelectedTime(s.time)}
                      >
                        <span>{formatTime(s.time)}</span>
                        <small>{s.available ? `${s.remaining} left` : 'Full'}</small>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <div className="form-row">
                <div className="field">
                  <label htmlFor="book-phone">Phone number (optional)</label>
                  <input id="book-phone" value={phone} placeholder="+91 98765 43210" onChange={(e) => setPhone(e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="book-notes">Notes (optional)</label>
                  <input id="book-notes" maxLength={500} placeholder="Any special requirements" value={notes} onChange={(e) => setNotes(e.target.value)} />
                </div>
              </div>

              <button type="submit" className="btn btn-primary btn-lg" disabled={submitting}>
                <CalendarPlus size={18} />
                {submitting ? 'Booking…' : 'Confirm Booking & Get Queue Token'}
              </button>
            </form>
          </div>
        </div>

        <div className="card">
          <div className="card-header"><h3>Booking Summary</h3></div>
          <div className="card-body">
            {selectedService ? (
              <div className="form-grid" style={{ gap: 12 }}>
                <div>
                  <span className="badge badge-serving">{selectedService.category}</span>
                  <h3 style={{ marginTop: 10 }}>{selectedService.name}</h3>
                  <p style={{ color: 'var(--text-secondary)', fontSize: 13 }}>{selectedService.description}</p>
                </div>
                <div className="hero-preview-row">
                  <span>Duration</span>
                  <strong><Clock size={13} style={{ verticalAlign: 'middle' }} /> {selectedService.durationMinutes} min</strong>
                </div>
                <div className="hero-preview-row">
                  <span>Date</span>
                  <strong>{date}</strong>
                </div>
                <div className="hero-preview-row">
                  <span>Time slot</span>
                  <strong>{selectedTime ? formatTime(selectedTime) : 'Walk-in'}</strong>
                </div>
                <div className="hero-preview-row">
                  <span>Fee</span>
                  <strong>{Number(selectedService.feeAmount) > 0 ? `$${Number(selectedService.feeAmount).toFixed(2)}` : 'Free'}</strong>
                </div>
                <div className="alert alert-success" style={{ marginBottom: 0 }}>
                  <CheckCircle2 size={16} />
                  <span>Double-booking protection and automatic queue numbering are enabled.</span>
                </div>
              </div>
            ) : (
              <p style={{ color: 'var(--text-muted)' }}>Select a service to preview details.</p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
