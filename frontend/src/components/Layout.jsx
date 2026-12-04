import { useNavigate } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';
import { useAuth } from '../auth.jsx';
import { ROLE_LABEL } from '../format.js';
import NotificationBell from './NotificationBell.jsx';

export default function Layout({ children }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const signOut = () => {
    logout();
    queryClient.clear();
    navigate('/login', { replace: true });
  };

  return (
    <div className="shell">
      <header className="topbar">
        <div className="brand">Hostel Outpass</div>
        <div className="topbar-right">
          <NotificationBell />
          <span className="who">
            {user.name}
            <small>{ROLE_LABEL[user.role]}</small>
          </span>
          <button type="button" className="btn btn-quiet" onClick={signOut}>Sign out</button>
        </div>
      </header>
      <main className="content">{children}</main>
    </div>
  );
}
