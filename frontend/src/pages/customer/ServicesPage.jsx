import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Briefcase, Clock, Users, CalendarPlus } from 'lucide-react';
import { serviceApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { PublicNavbar, PublicFooter } from '../../components/PublicLayout';
import { EmptyState, LoadingSpinner } from '../../components/Common';

export function ServicesPage({ isPublic = false }) {
  const { isAuthenticated } = useAuth();
  const [services, setServices] = useState([]);
  const [category, setCategory] = useState('ALL');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    serviceApi.list(false)
      .then(setServices)
      .finally(() => setLoading(false));
  }, []);

  const categories = ['ALL', ...new Set(services.map((s) => s.category))];
  const filtered = category === 'ALL' ? services : services.filter((s) => s.category === category);

  const content = (
    <div className={isPublic ? 'container section' : ''}>
      <div className="page-header">
        <div>
          <h1>Available Services</h1>
          <p>Select a service to view open slots and book an appointment.</p>
        </div>
        <div className="filter-bar">
          {categories.map((c) => (
            <button
              key={c}
              type="button"
              className={`btn btn-sm ${category === c ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setCategory(c)}
            >
              {c === 'ALL' ? 'All Services' : c}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : filtered.length === 0 ? (
        <EmptyState icon={<Briefcase size={34} />} title="No services available" description="Check back soon for available service desks." />
      ) : (
        <div className="grid-3">
          {filtered.map((s) => (
            <div key={s.id} className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div className="card-body" style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                  <span className="badge badge-serving">{s.category}</span>
                  <span style={{ fontWeight: 700, color: 'var(--text)' }}>
                    {Number(s.feeAmount) > 0 ? `$${Number(s.feeAmount).toFixed(2)}` : 'Free'}
                  </span>
                </div>
                <div>
                  <h3 style={{ fontSize: 18, marginBottom: 6 }}>{s.name}</h3>
                  <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13.5 }}>
                    {s.description || 'Scheduled appointment and live queue desk service.'}
                  </p>
                </div>
                <div style={{ display: 'flex', gap: 14, color: 'var(--text-muted)', fontSize: 12.5, marginTop: 'auto' }}>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                    <Clock size={14} /> {s.durationMinutes} min
                  </span>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                    <Users size={14} /> {s.maxCapacityPerSlot} / slot
                  </span>
                </div>
                <Link
                  to={isAuthenticated ? `/book?serviceId=${s.id}` : '/login'}
                  className="btn btn-primary btn-block"
                >
                  <CalendarPlus size={16} /> Book Now
                </Link>
              </div>
            </div>
          ))}
        </div>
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
