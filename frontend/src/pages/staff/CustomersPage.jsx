import { useEffect, useState } from 'react';
import { Users } from 'lucide-react';
import { userApi } from '../../api/services';
import { EmptyState, formatDateTime, initials, LoadingSpinner } from '../../components/Common';

export function CustomersPage() {
  const [customers, setCustomers] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    userApi.listCustomers()
      .then(setCustomers)
      .finally(() => setLoading(false));
  }, []);

  const filtered = customers.filter((c) => {
    const q = search.trim().toLowerCase();
    return !q || c.fullName.toLowerCase().includes(q) || c.email.toLowerCase().includes(q);
  });

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Customers</h1>
          <p>Directory of registered QueueFlow customers.</p>
        </div>
        <input className="filter-input" placeholder="Search name or email…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      <div className="card">
        {loading ? (
          <LoadingSpinner />
        ) : filtered.length === 0 ? (
          <EmptyState icon={<Users size={34} />} title="No customers found" description="Registered customers will appear here." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Customer</th><th>Phone</th><th>Status</th><th>Joined</th></tr>
              </thead>
              <tbody>
                {filtered.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <div className="person-cell">
                        <div className="avatar">{initials(c.fullName)}</div>
                        <div><strong>{c.fullName}</strong><small>{c.email}</small></div>
                      </div>
                    </td>
                    <td>{c.phone || '—'}</td>
                    <td><span className={`badge ${c.active ? 'badge-active' : 'badge-inactive'}`}>{c.active ? 'Active' : 'Inactive'}</span></td>
                    <td>{formatDateTime(c.createdAt)}</td>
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
