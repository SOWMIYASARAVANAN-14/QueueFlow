import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight, BellRing, Building2, CalendarCheck2, Clock, GraduationCap,
  HeartPulse, Landmark, ShieldCheck, Users, Zap
} from 'lucide-react';
import { PublicNavbar, PublicFooter } from '../../components/PublicLayout';
import { queueApi } from '../../api/services';
import { todayIso, StatusBadge } from '../../components/Common';

export function LandingPage() {
  const [board, setBoard] = useState(null);

  useEffect(() => {
    queueApi.board(todayIso()).then(setBoard).catch(() => {});
  }, []);

  const features = [
    { icon: <Zap size={21} />, title: 'Real-Time Live Queues', desc: 'Instant WebSocket updates keep customers and staff synchronized without refreshing the page.' },
    { icon: <CalendarCheck2 size={21} />, title: 'Conflict-Free Booking', desc: 'Transactional slot capacity checks and pessimistic locking eliminate double bookings under peak load.' },
    { icon: <Clock size={21} />, title: 'Wait-Time Intelligence', desc: 'Dynamic queue positions and estimated wait times calculated directly by the backend engine.' },
    { icon: <ShieldCheck size={21} />, title: 'Role-Based Security', desc: 'JWT authentication, BCrypt hashing, and strict ADMIN, STAFF, and CUSTOMER authorization boundaries.' },
    { icon: <BellRing size={21} />, title: 'Smart Notifications', desc: 'Automatic booking confirmations, approaching-turn alerts, reminders, and completion notices.' },
    { icon: <Users size={21} />, title: 'Operational Analytics', desc: 'Track waiting volume, completion trends, average wait duration, and peak hours from live database metrics.' },
  ];

  const industries = [
    { icon: <HeartPulse size={16} />, name: 'Hospitals & Clinics' },
    { icon: <Landmark size={16} />, name: 'Banks' },
    { icon: <GraduationCap size={16} />, name: 'Colleges' },
    { icon: <Building2 size={16} />, name: 'Government Centres' },
    { icon: <Users size={16} />, name: 'Customer Service' },
  ];

  return (
    <div>
      <PublicNavbar />
      <section className="hero">
        <div className="container hero-grid">
          <div>
            <span className="hero-pill">
              <span className="live-dot" style={{ color: '#2563eb' }} />
              Real-Time Queue &amp; Appointment Platform
            </span>
            <h1>Eliminate long waits with intelligent live queues.</h1>
            <p>
              QueueFlow helps hospitals, banks, colleges, and service centres coordinate appointments,
              automate queue tokens, notify customers in real time, and monitor operations from one dashboard.
            </p>
            <div className="hero-cta">
              <Link to="/register" className="btn btn-primary btn-lg">
                Book an Appointment <ArrowRight size={17} />
              </Link>
              <Link to="/live-queue" className="btn btn-secondary btn-lg">
                View Live Queue
              </Link>
            </div>
          </div>

          <div className="hero-card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
              <div>
                <div style={{ fontSize: 11, fontWeight: 700, color: '#64748b', textTransform: 'uppercase', letterSpacing: '0.08em' }}>
                  Live Queue Snapshot
                </div>
                <h3 style={{ fontSize: 18, marginTop: 2 }}>Today&apos;s Operations</h3>
              </div>
              <span className="live-indicator"><span className="live-dot" /> Live</span>
            </div>

            <div style={{ background: 'linear-gradient(135deg,#2563eb,#4f46e5)', color: '#fff', borderRadius: 14, padding: 18, marginBottom: 14 }}>
              <div style={{ fontSize: 11, opacity: 0.85, fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.08em' }}>
                Now Serving
              </div>
              <div style={{ fontSize: 38, fontWeight: 800, fontVariantNumeric: 'tabular-nums' }}>
                {board?.currentlyServing ? `#${String(board.currentlyServing.queueNumber).padStart(3, '0')}` : '—'}
              </div>
              <div style={{ fontSize: 13, opacity: 0.9 }}>
                {board?.currentlyServing ? board.currentlyServing.serviceName : 'No customer currently at desk'}
              </div>
            </div>

            <div className="hero-preview-row">
              <span style={{ color: '#475569', fontWeight: 600 }}>Waiting in queue</span>
              <strong className="tabular">{board?.waitingCount ?? 0}</strong>
            </div>
            <div className="hero-preview-row">
              <span style={{ color: '#475569', fontWeight: 600 }}>Completed today</span>
              <strong className="tabular">{board?.completedCount ?? 0}</strong>
            </div>
            <div className="hero-preview-row">
              <span style={{ color: '#475569', fontWeight: 600 }}>Avg. wait estimate</span>
              <strong className="tabular">{board?.averageWaitMinutes ?? 0} min</strong>
            </div>
            {board?.waiting?.slice(0, 2).map((item) => (
              <div key={item.id} className="hero-preview-row">
                <span style={{ fontWeight: 600, color: '#0f172a' }}>
                  #{String(item.queueNumber).padStart(3, '0')} · {item.serviceName}
                </span>
                <StatusBadge status={item.status} />
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="section-head">
            <span className="section-eyebrow">Built for Operations</span>
            <h2>Everything you need to run faster queues</h2>
            <p>Designed with Spring Boot, PostgreSQL, Redis, WebSockets, and React for reliable real-world service flow.</p>
          </div>
          <div className="feature-grid">
            {features.map((f) => (
              <div key={f.title} className="feature-card">
                <div className="feature-icon">{f.icon}</div>
                <h3>{f.title}</h3>
                <p>{f.desc}</p>
              </div>
            ))}
          </div>

          <div className="industry-pills">
            {industries.map((ind) => (
              <span key={ind.name} className="industry-pill">
                {ind.icon} {ind.name}
              </span>
            ))}
          </div>
        </div>
      </section>

      <PublicFooter />
    </div>
  );
}
