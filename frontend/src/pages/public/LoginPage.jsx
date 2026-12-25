import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Activity, LogIn } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { PublicNavbar } from '../../components/PublicLayout';

export function LoginPage() {
  const { login, homePathForRole } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    if (!form.email.trim() || !form.password) {
      setError('Please enter your email and password.');
      return;
    }
    setBusy(true);
    try {
      const user = await login(form.email.trim(), form.password);
      toast.success(`Welcome back, ${user.fullName}!`);
      const next = location.state?.from?.pathname;
      navigate(next && next !== '/login' ? next : homePathForRole(user.role), { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid email or password.'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <PublicNavbar />
      <div className="auth-page">
        <div className="auth-card">
          <div className="brand-mark">
            <span className="brand-icon"><Activity size={19} /></span>
            <span>Queue<span className="brand-accent">Flow</span></span>
          </div>
          <h1>Welcome back</h1>
          <p className="auth-subtitle">Sign in to manage your appointments and live queues.</p>

          {error && <div className="alert alert-error" role="alert">{error}</div>}

          <form className="form-grid" onSubmit={handleSubmit} noValidate>
            <div className="field">
              <label htmlFor="login-email">Email address</label>
              <input
                id="login-email"
                type="email"
                required
                autoComplete="email"
                placeholder="you@example.com"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
              />
            </div>
            <div className="field">
              <label htmlFor="login-password">Password</label>
              <input
                id="login-password"
                type="password"
                required
                autoComplete="current-password"
                placeholder="Enter your password"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
              />
            </div>
            <button type="submit" className="btn btn-primary btn-block btn-lg" disabled={busy}>
              <LogIn size={17} />
              {busy ? 'Signing in…' : 'Sign in'}
            </button>
          </form>

          <div className="auth-footer-link">
            Don&apos;t have an account? <Link to="/register">Create a customer account</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
