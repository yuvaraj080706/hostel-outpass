import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import api from '../api.js';
import { formatTime } from '../format.js';

export default function NotificationBell() {
  const [open, setOpen] = useState(false);
  const queryClient = useQueryClient();

  // Simple polling every 30 seconds instead of WebSockets.
  const { data: items = [] } = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => (await api.get('/notifications')).data,
    refetchInterval: 30000,
  });

  const markRead = useMutation({
    mutationFn: (id) => api.post(`/notifications/${id}/read`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  const unread = items.filter((n) => !n.seen).length;

  return (
    <div className="bell">
      <button type="button" className="btn btn-quiet" onClick={() => setOpen((o) => !o)} aria-expanded={open}>
        Notifications{unread > 0 && <span className="count">{unread}</span>}
      </button>
      {open && (
        <div className="bell-panel" role="region" aria-label="Notifications">
          {items.length === 0 && <p className="empty">Nothing new yet.</p>}
          <ul>
            {items.map((n) => (
              <li key={n.id} className={n.seen ? 'seen' : 'unseen'}>
                <p>{n.message}</p>
                <div className="bell-meta">
                  <time>{formatTime(n.createdAt)}</time>
                  {!n.seen && (
                    <button type="button" className="link-button" onClick={() => markRead.mutate(n.id)}>
                      Mark as read
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
