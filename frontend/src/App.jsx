import { Navigate, Route, Routes } from 'react-router-dom';
import { homePath, useAuth } from './auth.jsx';
import Layout from './components/Layout.jsx';
import Login from './pages/Login.jsx';
import StudentDashboard from './pages/StudentDashboard.jsx';
import ParentDashboard from './pages/ParentDashboard.jsx';
import WardenDashboard from './pages/WardenDashboard.jsx';
import GuardDashboard from './pages/GuardDashboard.jsx';
import AdminDashboard from './pages/AdminDashboard.jsx';

function Protected({ roles, children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (!roles.includes(user.role)) return <Navigate to={homePath(user.role)} replace />;
  return <Layout>{children}</Layout>;
}

function Home() {
  const { user } = useAuth();
  return <Navigate to={user ? homePath(user.role) : '/login'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Login initialMode="register" />} />
      <Route path="/student" element={<Protected roles={['STUDENT']}><StudentDashboard /></Protected>} />
      <Route path="/parent" element={<Protected roles={['PARENT']}><ParentDashboard /></Protected>} />
      <Route path="/warden" element={<Protected roles={['WARDEN']}><WardenDashboard /></Protected>} />
      <Route path="/guard" element={<Protected roles={['GUARD']}><GuardDashboard /></Protected>} />
      <Route path="/admin" element={<Protected roles={['ADMIN']}><AdminDashboard /></Protected>} />
      <Route path="*" element={<Home />} />
    </Routes>
  );
}
