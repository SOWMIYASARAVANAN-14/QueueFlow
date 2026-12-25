import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { WebSocketProvider } from './context/WebSocketContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AppLayout } from './components/AppLayout';

import { LandingPage } from './pages/public/LandingPage';
import { AboutPage } from './pages/public/AboutPage';
import { LoginPage } from './pages/public/LoginPage';
import { RegisterPage } from './pages/public/RegisterPage';

import { CustomerDashboard } from './pages/customer/CustomerDashboard';
import { ServicesPage } from './pages/customer/ServicesPage';
import { BookAppointmentPage } from './pages/customer/BookAppointmentPage';
import { MyAppointmentsPage } from './pages/customer/MyAppointmentsPage';
import { LiveQueueTrackingPage } from './pages/customer/LiveQueueTrackingPage';

import { StaffDashboard } from './pages/staff/StaffDashboard';
import { StaffQueueManagementPage } from './pages/staff/StaffQueueManagementPage';
import { CustomersPage } from './pages/staff/CustomersPage';

import { AdminDashboard } from './pages/admin/AdminDashboard';
import { AdminAppointmentsPage } from './pages/admin/AdminAppointmentsPage';
import { AdminUsersPage } from './pages/admin/AdminUsersPage';
import { AdminServicesPage } from './pages/admin/AdminServicesPage';
import { AdminAnalyticsPage } from './pages/admin/AdminAnalyticsPage';

import { ProfilePage } from './pages/shared/ProfilePage';
import { NotificationsPage } from './pages/shared/NotificationsPage';
import { AppointmentDetailsPage } from './pages/shared/AppointmentDetailsPage';

function WithLayout({ roles, children }) {
  return (
    <ProtectedRoute allowedRoles={roles}>
      <AppLayout>{children}</AppLayout>
    </ProtectedRoute>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <WebSocketProvider>
            <Routes>
              {/* Public Routes */}
              <Route path="/" element={<LandingPage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/services" element={<ServicesPage isPublic />} />
              <Route path="/live-queue" element={<LiveQueueTrackingPage isPublic />} />

              {/* Customer Routes */}
              <Route path="/dashboard" element={<WithLayout roles={['CUSTOMER']}><CustomerDashboard /></WithLayout>} />
              <Route path="/book" element={<WithLayout roles={['CUSTOMER', 'STAFF', 'ADMIN']}><BookAppointmentPage /></WithLayout>} />
              <Route path="/my-appointments" element={<WithLayout roles={['CUSTOMER']}><MyAppointmentsPage /></WithLayout>} />
              <Route path="/browse-services" element={<WithLayout roles={['CUSTOMER']}><ServicesPage /></WithLayout>} />
              <Route path="/queue-tracker" element={<WithLayout roles={['CUSTOMER', 'STAFF', 'ADMIN']}><LiveQueueTrackingPage /></WithLayout>} />

              {/* Staff Routes */}
              <Route path="/staff" element={<WithLayout roles={['STAFF', 'ADMIN']}><StaffDashboard /></WithLayout>} />
              <Route path="/staff/queue" element={<WithLayout roles={['STAFF', 'ADMIN']}><StaffQueueManagementPage /></WithLayout>} />
              <Route path="/staff/appointments" element={<WithLayout roles={['STAFF', 'ADMIN']}><AdminAppointmentsPage title="Assigned Appointments" /></WithLayout>} />
              <Route path="/staff/customers" element={<WithLayout roles={['STAFF', 'ADMIN']}><CustomersPage /></WithLayout>} />
              <Route path="/staff/services" element={<WithLayout roles={['STAFF', 'ADMIN']}><AdminServicesPage /></WithLayout>} />

              {/* Admin Routes */}
              <Route path="/admin" element={<WithLayout roles={['ADMIN']}><AdminDashboard /></WithLayout>} />
              <Route path="/admin/appointments" element={<WithLayout roles={['ADMIN']}><AdminAppointmentsPage /></WithLayout>} />
              <Route path="/admin/queue" element={<WithLayout roles={['ADMIN']}><StaffQueueManagementPage title="Queue Monitoring" /></WithLayout>} />
              <Route path="/admin/analytics" element={<WithLayout roles={['ADMIN']}><AdminAnalyticsPage /></WithLayout>} />
              <Route path="/admin/services" element={<WithLayout roles={['ADMIN']}><AdminServicesPage /></WithLayout>} />
              <Route path="/admin/users" element={<WithLayout roles={['ADMIN']}><AdminUsersPage /></WithLayout>} />

              {/* Shared Authenticated Routes */}
              <Route path="/appointments/:id" element={<WithLayout><AppointmentDetailsPage /></WithLayout>} />
              <Route path="/notifications" element={<WithLayout><NotificationsPage /></WithLayout>} />
              <Route path="/profile" element={<WithLayout><ProfilePage /></WithLayout>} />

              {/* Fallback */}
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </WebSocketProvider>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
