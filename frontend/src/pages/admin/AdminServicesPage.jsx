import { useCallback, useEffect, useState } from 'react';
import { Briefcase, Edit2, Plus } from 'lucide-react';
import { serviceApi, userApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { EmptyState, LoadingSpinner, Modal } from '../../components/Common';

const BLANK = { name: '', category: 'General', description: '', durationMinutes: 20, maxCapacityPerSlot: 2, feeAmount: 0, assignedStaffId: '' };

export function AdminServicesPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const toast = useToast();
  const [services, setServices] = useState([]);
  const [staff, setStaff] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(BLANK);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [svcList, staffList] = await Promise.all([
        serviceApi.list(true),
        userApi.listStaff().catch(() => []),
      ]);
      setServices(svcList);
      setStaff(staffList);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => { load(); }, [load]);

  function openCreate() {
    setEditingId(null);
    setForm(BLANK);
    setModalOpen(true);
  }

  function openEdit(s) {
    setEditingId(s.id);
    setForm({
      name: s.name,
      category: s.category,
      description: s.description || '',
      durationMinutes: s.durationMinutes,
      maxCapacityPerSlot: s.maxCapacityPerSlot,
      feeAmount: Number(s.feeAmount || 0),
      assignedStaffId: s.assignedStaffId ? String(s.assignedStaffId) : '',
    });
    setModalOpen(true);
  }

  async function save(e) {
    e.preventDefault();
    setBusy(true);
    try {
      const payload = {
        ...form,
        durationMinutes: Number(form.durationMinutes),
        maxCapacityPerSlot: Number(form.maxCapacityPerSlot),
        feeAmount: Number(form.feeAmount || 0),
        assignedStaffId: form.assignedStaffId ? Number(form.assignedStaffId) : null,
      };
      if (editingId) {
        await serviceApi.update(editingId, payload);
        toast.success('Service updated.');
      } else {
        await serviceApi.create(payload);
        toast.success('Service created with default weekday availability.');
      }
      setModalOpen(false);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function toggleActive(s) {
    try {
      await serviceApi.toggleActive(s.id, !s.active);
      toast.success(`Service ${!s.active ? 'activated' : 'deactivated'}.`);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Service Management</h1>
          <p>Configure offered services, slot durations, capacity limits, and assigned staff.</p>
        </div>
        {isAdmin && (
          <button className="btn btn-primary" onClick={openCreate}><Plus size={16} /> New Service</button>
        )}
      </div>

      <div className="card">
        {loading ? (
          <LoadingSpinner />
        ) : services.length === 0 ? (
          <EmptyState icon={<Briefcase size={34} />} title="No services configured" description="Create your first service offering." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Service</th><th>Category</th><th>Duration</th><th>Capacity / Slot</th><th>Assigned Staff</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {services.map((s) => (
                  <tr key={s.id}>
                    <td><strong>{s.name}</strong><br /><small style={{ color: '#64748b' }}>{s.description || '—'}</small></td>
                    <td><span className="badge badge-serving">{s.category}</span></td>
                    <td>{s.durationMinutes} min</td>
                    <td>{s.maxCapacityPerSlot}</td>
                    <td>{s.assignedStaffName || 'Unassigned'}</td>
                    <td><span className={`badge ${s.active ? 'badge-active' : 'badge-inactive'}`}>{s.active ? 'Active' : 'Inactive'}</span></td>
                    <td>
                      <div className="table-actions">
                        <button className="btn btn-sm btn-secondary" onClick={() => openEdit(s)}><Edit2 size={13} /> Edit</button>
                        {isAdmin && (
                          <button className={`btn btn-sm ${s.active ? 'btn-danger' : 'btn-success'}`} onClick={() => toggleActive(s)}>
                            {s.active ? 'Deactivate' : 'Activate'}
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

      <Modal open={modalOpen} title={editingId ? 'Edit Service' : 'Create New Service'} onClose={() => setModalOpen(false)}>
        <form className="form-grid" onSubmit={save}>
          <div className="form-row">
            <div className="field">
              <label>Service name</label>
              <input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </div>
            <div className="field">
              <label>Category</label>
              <input required value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} placeholder="Healthcare, Banking…" />
            </div>
          </div>
          <div className="field">
            <label>Description</label>
            <textarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </div>
          <div className="form-row">
            <div className="field">
              <label>Duration (minutes)</label>
              <input type="number" min={5} max={480} required value={form.durationMinutes} onChange={(e) => setForm({ ...form, durationMinutes: e.target.value })} />
            </div>
            <div className="field">
              <label>Capacity per slot</label>
              <input type="number" min={1} max={100} required value={form.maxCapacityPerSlot} onChange={(e) => setForm({ ...form, maxCapacityPerSlot: e.target.value })} />
            </div>
          </div>
          <div className="form-row">
            <div className="field">
              <label>Fee amount</label>
              <input type="number" min={0} step="0.01" value={form.feeAmount} onChange={(e) => setForm({ ...form, feeAmount: e.target.value })} />
            </div>
            <div className="field">
              <label>Assigned staff</label>
              <select value={form.assignedStaffId} onChange={(e) => setForm({ ...form, assignedStaffId: e.target.value })}>
                <option value="">Any available staff</option>
                {staff.map((st) => <option key={st.id} value={st.id}>{st.fullName}</option>)}
              </select>
            </div>
          </div>
          <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save Service'}</button>
        </form>
      </Modal>
    </div>
  );
}
