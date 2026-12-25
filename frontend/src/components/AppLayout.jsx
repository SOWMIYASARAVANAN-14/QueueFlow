import { useEffect, useState } from 'react';
import { NavLink, Link, useNavigate } from 'react-router-dom';
import {
  Activity, BarChart3, Bell, Briefcase, CalendarCheck2, CalendarPlus,
  LayoutDashboard, ListOrdered, LogOut, Menu, MonitorPlay, UserCircle2,
  Users, X
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useWebSocket } from '../context/WebSocketContext';
import { useToast } from '../context/ToastContext';
import { notificationApi } from '../api/services';
import { initials, LiveIndicator } from './Common';

function navItemsForRole(role) {
  if (role === 'ADMIN') {
    return [
      { label: 'Overview', to: '/admin', icon: LayoutDashboard, end: true },
      { label: 'Appointments', to: '/admin/appointments', icon: CalendarCheck2 },
      { label: 'Queue Monitor', to: '/admin/queue', icon: MonitorPlay },
      { label: 'Analytics', to: '/admin/analytics', icon: BarChart3 },
      { label: 'Services', to: '/admin/services', icon: Briefcase },
      { label: 'Users & Staff', to: '/admin/users', icon: Users },
      { label: 'Notifications', to: '/notifications', icon: Bell },
      { label: 'Profile', to: '/profile', icon: UserCircle2 },
    ];
  }
  if (role === 'STAFF') {
    return [
      { label: 'Dashboard', to: '/staff', icon: LayoutDashboard, end: true },
      { label: 'Queue Desk', to: '/staff/queue', icon: ListOrdered },
      { label: 'Appointments', to: '/staff/appointments', icon: CalendarCheck2 },
      { label: 'Customers', to: '/staff/customers', icon: Users },
      { label: 'Services', to: '/staff/services', icon: Briefcase },
      { label: 'Notifications', to: '/notifications', icon: Bell },
      { label: 'Profile', to: '/profile', icon: UserCircle2 },
    ];
  }
  return [
    { label: 'Dashboard', to: '/dashboard', icon: LayoutDashboard, end: true },
    { label: 'Book Appointment', to: '/book', icon: CalendarPlus },
    { label: 'My Appointments', to: '/my-appointments', icon: CalendarCheck2 },
    { label: 'Services', to: '/browse-services', icon: Briefcase },
    { label: 'Live Queue', to: '/queue-tracker', icon: ListOrdered },
    { label: 'Notifications', to: '/notifications', icon: Bell },
    { label: 'Profile', to: '/profile', icon: UserCircle2 },
  ];
}

export function AppLayout({ children }) {
  const { user, logout } = useAuth();
  const { connected, subscribe } = useWebSocket();
  const toast = useToast();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    let active = true;
    notificationApi.unreadCount()
      .then((res) => { if (active) setUnread(res.unreadCount || 0); })
      .catch(() => {});
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!user?.id) return;
    return subscribe(`/topic/user/${user.id}/notifications`, (notif) => {
      setUnread((c) => c + 1);
      toast.info(`${notif.title}: ${notif.message}`);
    });
  }, [user?.id, subscribe, toast]);

  async function handleLogout() {
    await logout();
    navigate('/login');
  }

  const items = navItemsForRole(user?.role);

  return (
    <div className="app-shell">
      <div
        className={`sidebar-backdrop ${sidebarOpen ? 'open' : ''}`}
        onClick={() => setSidebarOpen(false)}
      />
      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <Link to="/" className="brand-mark dark" onClick={() => setSidebarOpen(false)}>
            <span className="brand-icon"><Activity size={19} /></span>
            <span>Queue<span className="brand-accent">Flow</span></span>
          </Link>
          <button
            type="button"
            className="sidebar-close-btn"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close sidebar"
          >
            <X size={20} />
          </button>
        </div>

        <div className="sidebar-section">{user?.role || 'CUSTOMER'} WORKSPACE</div>
        <nav className="sidebar-nav">
          {items.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div className="sidebar-user">
            <div className="avatar dark">{initials(user?.fullName)}</div>
            <div className="sidebar-user-meta">
              <strong>{user?.fullName || 'User'}</strong>
              <span>{user?.role}</span>
            </div>
          </div>
          <button type="button" className="sidebar-logout" onClick={handleLogout}>
            <LogOut size={15} />
            Sign out
          </button>
        </div>
      </aside>

      <div className="app-main">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu-btn"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open menu"
            >
              <Menu size={20} />
            </button>
            <LiveIndicator connected={connected} />
          </div>
          <div className="topbar-right">
            <Link to="/notifications" className="icon-btn" aria-label="Notifications">
              <Bell size={18} />
              {unread > 0 && <span className="notif-badge">{unread > 99 ? '99+' : unread}</span>}
            </Link>
            <Link to="/profile" className="avatar" title={user?.fullName}>
              {initials(user?.fullName)}
            </Link>
          </div>
        </header>

        <main className="page-content">{children}</main>
      </div>
    </div>
  );
}
