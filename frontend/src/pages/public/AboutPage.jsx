import { Link } from 'react-router-dom';
import { Cloud, Database, Lock, Radio, Server, Layers } from 'lucide-react';
import { PublicNavbar, PublicFooter } from '../../components/PublicLayout';

export function AboutPage() {
  const stack = [
    { icon: <Server size={20} />, title: 'Java 21 & Spring Boot', desc: 'Clean layered REST API with Spring Security, Bean Validation, JPA, OpenAPI/Swagger, and Actuator monitoring.' },
    { icon: <Database size={20} />, title: 'PostgreSQL 16 & Flyway', desc: 'Normalized relational schema with versioned migrations, foreign keys, indexes, and transactional queue counters.' },
    { icon: <Radio size={20} />, title: 'WebSocket / STOMP', desc: 'Live bi-directional broadcasts push queue position and status changes instantly to customer and staff screens.' },
    { icon: <Layers size={20} />, title: 'Redis Caching', desc: 'Caches live queue boards, analytics snapshots, and JWT revocation lists with graceful fallback when offline.' },
    { icon: <Lock size={20} />, title: 'Security First', desc: 'BCrypt password hashing, stateless JWT bearer auth, strict RBAC, CORS allowlists, and environment-injected secrets.' },
    { icon: <Cloud size={20} />, title: 'Docker & AWS Ready', desc: 'Containerized local stack, GitHub Actions CI/CD, Terraform IaC (ap-south-1), Nginx proxy, RDS, S3, and CloudWatch.' },
  ];

  return (
    <div>
      <PublicNavbar />
      <section className="section">
        <div className="container">
          <div className="section-head">
            <span className="section-eyebrow">About QueueFlow</span>
            <h1>Modernizing everyday waiting experiences</h1>
            <p>
              Customers lose hours waiting in uncertain queues across clinics, banks, universities, and citizen centres.
              QueueFlow brings transparent live queues, structured scheduling, and operational clarity together.
            </p>
          </div>
          <div className="feature-grid">
            {stack.map((item) => (
              <div key={item.title} className="feature-card">
                <div className="feature-icon">{item.icon}</div>
                <h3>{item.title}</h3>
                <p>{item.desc}</p>
              </div>
            ))}
          </div>
          <div style={{ textAlign: 'center', marginTop: 44 }}>
            <Link to="/register" className="btn btn-primary btn-lg">Create a free customer account</Link>
          </div>
        </div>
      </section>
      <PublicFooter />
    </div>
  );
}
