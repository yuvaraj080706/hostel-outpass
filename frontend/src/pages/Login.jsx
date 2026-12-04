import { useState } from 'react';
import { Navigate, useNavigate, useLocation } from 'react-router-dom';
import { errorMessage } from '../api.js';
import { homePath, useAuth } from '../auth.jsx';

const DEMO_ACCOUNTS = [
  { role: 'STUDENT', label: 'Student: Riya', id: 'riya@hostel.com' },
  { role: 'STUDENT', label: 'Student: Karan', id: 'karan@hostel.com' },
  { role: 'PARENT', label: 'Parent: Meera (Riya)', id: 'meera.parent@hostel.com' },
  { role: 'PARENT', label: 'Parent: Vijay (Karan)', id: 'vijay.parent@hostel.com' },
  { role: 'STAFF', label: 'Warden', id: 'warden@hostel.com' },
  { role: 'STAFF', label: 'Guard', id: 'guard@hostel.com' },
  { role: 'STAFF', label: 'Admin', id: 'admin@hostel.com' },
];

export default function Login({ initialMode = 'login', initialRole }) {
  const { user, login, registerStudent, registerParent } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const isRegisterRoute = location.pathname.startsWith('/register') || initialMode === 'register';
  const [mode, setMode] = useState(isRegisterRoute ? 'register' : 'login');

  const [roleTab, setRoleTab] = useState(() => {
    if (initialRole) return initialRole;
    if (location.pathname.includes('parent')) return 'PARENT';
    if (location.pathname.includes('student')) return 'STUDENT';
    return 'STUDENT';
  });

  // Login form state
  const [loginIdentifier, setLoginIdentifier] = useState('');
  const [loginPassword, setLoginPassword] = useState('');

  // Student register state
  const [studentForm, setStudentForm] = useState({
    name: '',
    registerNumber: '',
    email: '',
    hostel: 'Block A',
    room: '',
    password: '',
    confirmPassword: '',
  });

  // Parent register state
  const [parentForm, setParentForm] = useState({
    name: '',
    email: '',
    studentRegisterNumber: '',
    password: '',
    confirmPassword: '',
  });

  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to={homePath(user.role)} replace />;

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const next = await login(loginIdentifier, loginPassword);
      navigate(homePath(next.role), { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleStudentRegister = async (e) => {
    e.preventDefault();
    setError('');
    if (studentForm.password !== studentForm.confirmPassword) {
      setError('Passwords do not match');
      return;
    }
    if (studentForm.password.length < 6) {
      setError('Password must be at least 6 characters');
      return;
    }
    setBusy(true);
    try {
      const next = await registerStudent({
        name: studentForm.name,
        registerNumber: studentForm.registerNumber.trim().toUpperCase(),
        email: studentForm.email.trim().toLowerCase(),
        hostel: studentForm.hostel.trim(),
        room: studentForm.room.trim(),
        password: studentForm.password,
      });
      navigate(homePath(next.role), { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleParentRegister = async (e) => {
    e.preventDefault();
    setError('');
    if (parentForm.password !== parentForm.confirmPassword) {
      setError('Passwords do not match');
      return;
    }
    if (parentForm.password.length < 6) {
      setError('Password must be at least 6 characters');
      return;
    }
    setBusy(true);
    try {
      const next = await registerParent({
        name: parentForm.name,
        email: parentForm.email.trim().toLowerCase(),
        studentRegisterNumber: parentForm.studentRegisterNumber.trim().toUpperCase(),
        password: parentForm.password,
      });
      navigate(homePath(next.role), { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const fillDemo = (demo) => {
    setError('');
    setRoleTab(demo.role);
    setMode('login');
    setLoginIdentifier(demo.id);
    setLoginPassword('password123');
  };

  return (
    <div className="login">
      <section className="login-card">
        <div style={{ marginBottom: '1.25rem' }}>
          <h1>Hostel Outpass</h1>
          <p className="muted" style={{ margin: 0 }}>
            {mode === 'login' ? 'Sign in to access your dashboard' : 'Create an account to get started'}
          </p>
        </div>

        {/* Role Portal Tabs */}
        <div className="tabs" style={{ marginBottom: '1.25rem' }}>
          <button
            type="button"
            className={`tab ${roleTab === 'STUDENT' ? 'active' : ''}`}
            onClick={() => { setRoleTab('STUDENT'); setError(''); }}
          >
            Student
          </button>
          <button
            type="button"
            className={`tab ${roleTab === 'PARENT' ? 'active' : ''}`}
            onClick={() => { setRoleTab('PARENT'); setError(''); }}
          >
            Parent
          </button>
          <button
            type="button"
            className={`tab ${roleTab === 'STAFF' ? 'active' : ''}`}
            onClick={() => { setRoleTab('STAFF'); setMode('login'); setError(''); }}
          >
            Staff
          </button>
        </div>

        {/* Mode Switch for Student & Parent */}
        {roleTab !== 'STAFF' && (
          <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1.25rem', background: 'var(--paper)', padding: '4px', borderRadius: '8px' }}>
            <button
              type="button"
              className={`btn ${mode === 'login' ? 'btn-primary' : 'btn-quiet'}`}
              style={{ flex: 1, justifyContent: 'center', border: 'none' }}
              onClick={() => { setMode('login'); setError(''); }}
            >
              Sign In
            </button>
            <button
              type="button"
              className={`btn ${mode === 'register' ? 'btn-primary' : 'btn-quiet'}`}
              style={{ flex: 1, justifyContent: 'center', border: 'none' }}
              onClick={() => { setMode('register'); setError(''); }}
            >
              Register
            </button>
          </div>
        )}

        {/* Forms */}
        {mode === 'login' ? (
          <form onSubmit={handleLogin} className="stack">
            <label>
              {roleTab === 'STUDENT' ? 'Register Number or Email' : 'Email Address'}
              <input
                type={roleTab === 'STUDENT' ? 'text' : 'email'}
                placeholder={roleTab === 'STUDENT' ? 'e.g. REG1001 or riya@hostel.com' : 'e.g. parent@hostel.com'}
                value={loginIdentifier}
                onChange={(e) => setLoginIdentifier(e.target.value)}
                required
                autoFocus
              />
            </label>
            <label>
              Password
              <input
                type="password"
                placeholder="Enter password"
                value={loginPassword}
                onChange={(e) => setLoginPassword(e.target.value)}
                required
              />
            </label>

            {error && <p className="error" role="alert">{error}</p>}

            <button type="submit" className="btn btn-primary btn-big" disabled={busy} style={{ width: '100%', justifyContent: 'center' }}>
              {busy ? 'Signing in...' : `Sign in as ${roleTab === 'STUDENT' ? 'Student' : roleTab === 'PARENT' ? 'Parent' : 'Staff'}`}
            </button>

            {roleTab !== 'STAFF' && (
              <p className="hint" style={{ textAlign: 'center', marginTop: '0.5rem' }}>
                Don't have an account?{' '}
                <button
                  type="button"
                  className="link-button"
                  onClick={() => { setMode('register'); setError(''); }}
                >
                  Register here
                </button>
              </p>
            )}
          </form>
        ) : roleTab === 'STUDENT' ? (
          <form onSubmit={handleStudentRegister} className="stack">
            <label>
              Full Name
              <input
                type="text"
                placeholder="e.g. Riya Sharma"
                value={studentForm.name}
                onChange={(e) => setStudentForm({ ...studentForm, name: e.target.value })}
                required
                autoFocus
              />
            </label>
            <label>
              Register Number
              <input
                type="text"
                placeholder="e.g. REG1003"
                value={studentForm.registerNumber}
                onChange={(e) => setStudentForm({ ...studentForm, registerNumber: e.target.value })}
                required
              />
            </label>
            <label>
              Email Address
              <input
                type="email"
                placeholder="e.g. student@hostel.com"
                value={studentForm.email}
                onChange={(e) => setStudentForm({ ...studentForm, email: e.target.value })}
                required
              />
            </label>
            <div className="row">
              <label>
                Hostel Block
                <input
                  type="text"
                  placeholder="e.g. Block A"
                  value={studentForm.hostel}
                  onChange={(e) => setStudentForm({ ...studentForm, hostel: e.target.value })}
                  required
                />
              </label>
              <label>
                Room Number
                <input
                  type="text"
                  placeholder="e.g. A-204"
                  value={studentForm.room}
                  onChange={(e) => setStudentForm({ ...studentForm, room: e.target.value })}
                  required
                />
              </label>
            </div>
            <div className="row">
              <label>
                Password
                <input
                  type="password"
                  placeholder="Min 6 characters"
                  value={studentForm.password}
                  onChange={(e) => setStudentForm({ ...studentForm, password: e.target.value })}
                  required
                />
              </label>
              <label>
                Confirm Password
                <input
                  type="password"
                  placeholder="Repeat password"
                  value={studentForm.confirmPassword}
                  onChange={(e) => setStudentForm({ ...studentForm, confirmPassword: e.target.value })}
                  required
                />
              </label>
            </div>

            {error && <p className="error" role="alert">{error}</p>}

            <button type="submit" className="btn btn-primary btn-big" disabled={busy} style={{ width: '100%', justifyContent: 'center' }}>
              {busy ? 'Creating Student Account...' : 'Register as Student'}
            </button>

            <p className="hint" style={{ textAlign: 'center', marginTop: '0.5rem' }}>
              Already registered?{' '}
              <button
                type="button"
                className="link-button"
                onClick={() => { setMode('login'); setError(''); }}
              >
                Sign in
              </button>
            </p>
          </form>
        ) : (
          <form onSubmit={handleParentRegister} className="stack">
            <label>
              Parent / Guardian Full Name
              <input
                type="text"
                placeholder="e.g. Meera Sharma"
                value={parentForm.name}
                onChange={(e) => setParentForm({ ...parentForm, name: e.target.value })}
                required
                autoFocus
              />
            </label>
            <label>
              Parent Email Address
              <input
                type="email"
                placeholder="e.g. parent@example.com"
                value={parentForm.email}
                onChange={(e) => setParentForm({ ...parentForm, email: e.target.value })}
                required
              />
            </label>
            <label>
              Child's Register Number
              <input
                type="text"
                placeholder="e.g. REG1001"
                value={parentForm.studentRegisterNumber}
                onChange={(e) => setParentForm({ ...parentForm, studentRegisterNumber: e.target.value })}
                required
              />
              <span className="hint">
                Enter your ward's student register number (e.g. REG1001) to automatically link your accounts.
              </span>
            </label>
            <div className="row">
              <label>
                Password
                <input
                  type="password"
                  placeholder="Min 6 characters"
                  value={parentForm.password}
                  onChange={(e) => setParentForm({ ...parentForm, password: e.target.value })}
                  required
                />
              </label>
              <label>
                Confirm Password
                <input
                  type="password"
                  placeholder="Repeat password"
                  value={parentForm.confirmPassword}
                  onChange={(e) => setParentForm({ ...parentForm, confirmPassword: e.target.value })}
                  required
                />
              </label>
            </div>

            {error && <p className="error" role="alert">{error}</p>}

            <button type="submit" className="btn btn-primary btn-big" disabled={busy} style={{ width: '100%', justifyContent: 'center' }}>
              {busy ? 'Registering & Linking...' : 'Register as Parent & Link Student'}
            </button>

            <p className="hint" style={{ textAlign: 'center', marginTop: '0.5rem' }}>
              Already registered?{' '}
              <button
                type="button"
                className="link-button"
                onClick={() => { setMode('login'); setError(''); }}
              >
                Sign in
              </button>
            </p>
          </form>
        )}

        {/* Demo Accounts Helper */}
        <div className="demo">
          <p className="muted" style={{ fontSize: '0.85rem' }}>
            Quick test accounts (password: password123). Click any to populate:
          </p>
          <div className="demo-list">
            {DEMO_ACCOUNTS.map((demo) => (
              <button
                key={demo.id}
                type="button"
                className="btn btn-quiet"
                style={{ fontSize: '0.85rem', padding: '0.35rem 0.65rem' }}
                onClick={() => fillDemo(demo)}
              >
                {demo.label}
              </button>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}
