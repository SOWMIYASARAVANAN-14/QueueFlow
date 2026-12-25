import { useCallback, useEffect, useState } from 'react';
import { Plus, Users } from 'lucide-react';
import { userApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { EmptyState, formatDateTime, initials, LoadingSpinner, Modal, RoleBadge } from '../../components/Common';

export function AdminUsersPage() {
  const toast = useToast();
  const [roleFilter, setRoleFilter] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0, last: true });
  const [loading, setLoading] = useState(true);
  const [createOpen, setCreateOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState({ fullName: '', email: '', password: '', role: 'STAFF', phone: '', department: '' });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await userApi.list({ role: roleFilter || undefined, search: search || undefined, page, size: 15 });
      setData(res);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [roleFilter, search, page, toast]);

  useEffect(() => { load(); }, [load]);

  async function handleCreate(e) {
    e.preventDefault();
    setBusy(true);
    try {
      await userApi.create(form);
      toast.success(`${form.role} account created.`);
      setCreateOpen(false);
      setForm({ fullName: '', email: '', password: '', role: 'STAFF', phone: '', department: '' });
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function toggleStatus(u) {
    try {
      await userApi.updateStatus(u.id, !u.active);
      toast.success(`Account ${!u.active ? 'activated' : 'deactivated'}.`);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }

  async function changeRole(u, role) {
    try {
      await userApi.updateRole(u.id, role);
      toast.success(`Updated ${u.fullName}'s role to ${role}.`);
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>User &amp; Staff Management</h1>
          <p>Provision staff/admin accounts, update roles, and manage access.</p>
        </div>
        <div className="filter-bar">
          <input className="filter-input" placeholder="Search name or email…" value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
          <select className="filter-input" value={roleFilter} onChange={(e) => { setRoleFilter(e.target.value); setPage(0); }}>
            <option value="">All Roles</option>
            <option value="ADMIN">Admin</option>
            <option value="STAFF">Staff</option>
            <option value="CUSTOMER">Customer</option>
          </select>
          <button className="btn btn-primary" onClick={() => setCreateOpen(true)}><Plus size={16} /> Add User</button>
        </div>
      </div>

      <div className="card">
        {loading ? (
          <LoadingSpinner />
        ) : data.content.length === 0 ? (
          <EmptyState icon={<Users size={34} />} title="No users found" description="Try adjusting your search criteria." />
        ) : (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>User</th><th>Department</th><th>Role</th><th>Status</th><th>Joined</th><th>Actions</th></tr>
                </thead>
                <tbody>
                  {data.content.map((u) => (
                    <tr key={u.id}>
                      <td>
                        <div className="person-cell">
                          <div className="avatar">{initials(u.fullName)}</div>
                          <div><strong>{u.fullName}</strong><small>{u.email}</small></div>
                        </div>
                      </td>
                      <td>{u.department || '—'}</td>
                      <td><RoleBadge role={u.role} /></td>
                      <td><span className={`badge ${u.active ? 'badge-active' : 'badge-inactive'}`}>{u.active ? 'Active' : 'Inactive'}</span></td>
                      <td>{formatDateTime(u.createdAt)}</td>
                      <td>
                        <div className="table-actions">
                          <select className="filter-input" style={{ height: 30, fontSize: 12 }} value={u.role} onChange={(e) => changeRole(u, e.target.value)}>
                            <option value="CUSTOMER">CUSTOMER</option>
                            <option value="STAFF">STAFF</option>
                            <option value="ADMIN">ADMIN</option>
                          </select>
                          <button className={`btn btn-sm ${u.active ? 'btn-danger' : 'btn-success'}`} onClick={() => toggleStatus(u)}>
                            {u.active ? 'Deactivate' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="pagination">
              <span>Showing {data.content.length} of {data.totalElements} users</span>
              <div className="table-actions">
                <button className="btn btn-sm btn-secondary" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Prev</button>
                <button className="btn btn-sm btn-secondary" disabled={data.last} onClick={() => setPage((p) => p + 1)}>Next</button>
              </div>
            </div>
          </>
        )}
      </div>

      <Modal open={createOpen} title="Create User / Staff Account" onClose={() => setCreateOpen(false)}>
        <form className="form-grid" onSubmit={handleCreate}>
          <div className="form-row">
            <div className="field">
              <label>Full name</label>
              <input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            </div>
            <div className="field">
              <label>Role</label>
              <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                <option value="STAFF">STAFF</option>
                <option value="ADMIN">ADMIN</option>
                <option value="CUSTOMER">CUSTOMER</option>
              </select>
            </div>
          </div>
          <div className="field">
            <label>Email</label>
            <input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </div>
          <div className="form-row">
            <div className="field">
              <label>Password (min 8 chars)</label>
              <input type="password" required minLength={8} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
            </div>
            <div className="field">
              <label>Department</label>
              <input value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} placeholder="e.g. Reception" />
            </div>
          </div>
          <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Creating…' : 'Create Account'}</button>
        </form>
      </Modal>
    </div>
  );
}
