import { useEffect, useState } from 'react';
import { KeyRound, Save } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractErrorMessage } from '../../api/client';
import { RoleBadge } from '../../components/Common';

export function ProfilePage() {
  const { user, refreshProfile } = useAuth();
  const toast = useToast();
  const [profile, setProfile] = useState({ fullName: '', phone: '', department: '' });
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPw, setSavingPw] = useState(false);
  const [pwError, setPwError] = useState('');

  useEffect(() => {
    if (user) {
      setProfile({
        fullName: user.fullName || '',
        phone: user.phone || '',
        department: user.department || '',
      });
    }
  }, [user]);

  async function saveProfile(e) {
    e.preventDefault();
    setSavingProfile(true);
    try {
      await authApi.updateProfile(profile);
      await refreshProfile();
      toast.success('Profile updated successfully.');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSavingProfile(false);
    }
  }

  async function changePassword(e) {
    e.preventDefault();
    setPwError('');
    if (pw.newPassword.length < 8) return setPwError('New password must be at least 8 characters.');
    if (pw.newPassword !== pw.confirmPassword) return setPwError('New passwords do not match.');
    setSavingPw(true);
    try {
      await authApi.changePassword({ currentPassword: pw.currentPassword, newPassword: pw.newPassword });
      setPw({ currentPassword: '', newPassword: '', confirmPassword: '' });
      toast.success('Password changed successfully.');
    } catch (err) {
      setPwError(extractErrorMessage(err));
    } finally {
      setSavingPw(false);
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Profile &amp; Security</h1>
          <p>Manage your account details and password.</p>
        </div>
        <RoleBadge role={user?.role} />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h2>Account Details</h2>
              <p>{user?.email}</p>
            </div>
          </div>
          <div className="card-body">
            <form className="form-grid" onSubmit={saveProfile}>
              <div className="field">
                <label>Full name</label>
                <input
                  required
                  value={profile.fullName}
                  onChange={(e) => setProfile({ ...profile, fullName: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Phone number</label>
                <input
                  value={profile.phone}
                  placeholder="+91 98765 43210"
                  onChange={(e) => setProfile({ ...profile, phone: e.target.value })}
                />
              </div>
              {user?.role !== 'CUSTOMER' && (
                <div className="field">
                  <label>Department</label>
                  <input
                    value={profile.department}
                    placeholder="e.g. Outpatient Desk"
                    onChange={(e) => setProfile({ ...profile, department: e.target.value })}
                  />
                </div>
              )}
              <div>
                <button type="submit" className="btn btn-primary" disabled={savingProfile}>
                  <Save size={16} />
                  {savingProfile ? 'Saving…' : 'Save changes'}
                </button>
              </div>
            </form>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2>Change Password</h2>
              <p>Keep your account protected with a strong password.</p>
            </div>
          </div>
          <div className="card-body">
            {pwError && <div className="alert alert-error">{pwError}</div>}
            <form className="form-grid" onSubmit={changePassword}>
              <div className="field">
                <label>Current password</label>
                <input
                  type="password"
                  required
                  value={pw.currentPassword}
                  onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })}
                />
              </div>
              <div className="field">
                <label>New password</label>
                <input
                  type="password"
                  required
                  minLength={8}
                  value={pw.newPassword}
                  onChange={(e) => setPw({ ...pw, newPassword: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Confirm new password</label>
                <input
                  type="password"
                  required
                  value={pw.confirmPassword}
                  onChange={(e) => setPw({ ...pw, confirmPassword: e.target.value })}
                />
              </div>
              <div>
                <button type="submit" className="btn btn-primary" disabled={savingPw}>
                  <KeyRound size={16} />
                  {savingPw ? 'Updating…' : 'Update password'}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
