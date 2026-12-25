import { Link } from 'react-router-dom';
import { Activity } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function PublicNavbar() {
  const { isAuthenticated, user, homePathForRole } = useAuth();

  return (
    <header className="public-nav">
      <div className="public-nav-inner">
        <Link to="/" className="brand-mark">
          <span className="brand-icon"><Activity size={20} /></span>
          <span>Queue<span className="brand-accent">Flow</span></span>
        </Link>
        <nav className="public-links">
          <Link to="/">Home</Link>
          <Link to="/services">Services</Link>
          <Link to="/live-queue">Live Queue</Link>
          <Link to="/about">About</Link>
        </nav>
        <div className="public-actions">
          {isAuthenticated ? (
            <Link to={homePathForRole(user?.role)} className="btn btn-primary">
              Go to Dashboard
            </Link>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost">Sign in</Link>
              <Link to="/register" className="btn btn-primary">Get started</Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

export function PublicFooter() {
  return (
    <footer className="public-footer">
      <div className="container public-footer-inner">
        <div className="brand-mark dark">
          <span className="brand-icon"><Activity size={18} /></span>
          <span>Queue<span className="brand-accent">Flow</span></span>
        </div>
        <div>Real-time appointment booking &amp; queue management platform.</div>
        <div>© {new Date().getFullYear()} QueueFlow</div>
      </div>
    </footer>
  );
}
