import { X } from 'lucide-react';

export function todayIso() {
  return new Date().toLocaleDateString('en-CA');
}

export function initials(name = 'Q') {
  return name
    .trim()
    .split(/\s+/)
    .map((p) => p[0] || '')
    .slice(0, 2)
    .join('')
    .toUpperCase() || 'Q';
}

export function formatTime(t) {
  if (!t) return 'Walk-in';
  const [h, m] = String(t).split(':');
  const hour = Number(h);
  if (Number.isNaN(hour)) return String(t);
  const ampm = hour >= 12 ? 'PM' : 'AM';
  const h12 = hour % 12 || 12;
  return `${h12}:${String(m || '00').padStart(2, '0')} ${ampm}`;
}

export function formatDateTime(dt) {
  if (!dt) return '—';
  const d = new Date(dt);
  if (Number.isNaN(d.getTime())) return String(dt);
  return d.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
}

export function StatusBadge({ status }) {
  const s = String(status || 'WAITING').toUpperCase();
  return <span className={`badge badge-${s.toLowerCase()}`}>{s}</span>;
}

export function RoleBadge({ role }) {
  const r = String(role || 'CUSTOMER').toUpperCase();
  return <span className={`badge badge-role-${r.toLowerCase()}`}>{r}</span>;
}

export function StatCard({ icon, label, value, sub, tone = 'blue' }) {
  return (
    <div className="stat-card">
      <div className={`stat-icon ${tone}`}>{icon}</div>
      <div style={{ minWidth: 0 }}>
        <div className="stat-label">{label}</div>
        <div className="stat-value tabular">{value ?? 0}</div>
        {sub && <div className="stat-sub">{sub}</div>}
      </div>
    </div>
  );
}

export function LiveIndicator({ connected }) {
  return (
    <span className={`live-indicator ${connected ? '' : 'offline'}`}>
      <span className="live-dot" />
      {connected ? 'Live' : 'Reconnecting'}
    </span>
  );
}

export function LoadingSpinner({ text = 'Loading…' }) {
  return (
    <div className="spinner-wrap" role="status">
      <div className="spinner" />
      <span>{text}</span>
    </div>
  );
}

export function EmptyState({ icon, title, description, action }) {
  return (
    <div className="empty-state">
      {icon && <div style={{ color: '#94a3b8', display: 'inline-flex' }}>{icon}</div>}
      <h3>{title}</h3>
      {description && <p>{description}</p>}
      {action}
    </div>
  );
}

export function Modal({ open, title, onClose, children, footer }) {
  if (!open) return null;
  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-head">
          <h3>{title}</h3>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close modal">
            <X size={16} />
          </button>
        </div>
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-foot">{footer}</div>}
      </div>
    </div>
  );
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  confirmTone = 'btn-danger-solid',
  busy = false,
  onConfirm,
  onCancel,
  children,
}) {
  return (
    <Modal
      open={open}
      title={title}
      onClose={onCancel}
      footer={
        <>
          <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={busy}>
            Cancel
          </button>
          <button type="button" className={`btn ${confirmTone}`} onClick={onConfirm} disabled={busy}>
            {busy ? 'Processing…' : confirmLabel}
          </button>
        </>
      }
    >
      <p style={{ margin: '0 0 12px', color: 'var(--text-secondary)' }}>{message}</p>
      {children}
    </Modal>
  );
}
