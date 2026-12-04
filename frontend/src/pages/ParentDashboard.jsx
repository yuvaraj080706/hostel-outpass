import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import api, { errorMessage } from '../api.js';
import PassCard from '../components/PassCard.jsx';
import StatusBadge from '../components/StatusBadge.jsx';

export default function ParentDashboard() {
  const queryClient = useQueryClient();
  const [newRegNo, setNewRegNo] = useState('');
  const [linkError, setLinkError] = useState('');
  const [linkSuccess, setLinkSuccess] = useState('');

  // 1. Fetch linked students
  const { data: students = [], isLoading: loadingStudents } = useQuery({
    queryKey: ['parents', 'students'],
    queryFn: async () => (await api.get('/parents/students')).data,
  });

  // 2. Fetch pending passes
  const { data: passes = [], isLoading: loadingPasses } = useQuery({
    queryKey: ['passes', 'pending'],
    queryFn: async () => (await api.get('/passes/pending')).data,
    refetchInterval: 30000,
  });

  // 3. Fetch past/all passes for linked students
  const { data: passHistory = [] } = useQuery({
    queryKey: ['passes', 'parent-history'],
    queryFn: async () => (await api.get('/passes/parent-history')).data,
    refetchInterval: 30000,
  });

  // Decide pass mutation
  const decide = useMutation({
    mutationFn: ({ id, action }) => api.post(`/passes/${id}/${action}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['passes'] });
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  // Link another student mutation
  const linkMutation = useMutation({
    mutationFn: async (registerNumber) => {
      return (await api.post('/parents/link', { registerNumber })).data;
    },
    onSuccess: (data) => {
      setLinkSuccess(`Successfully linked student ${data.name} (${data.registerNumber})`);
      setLinkError('');
      setNewRegNo('');
      queryClient.invalidateQueries({ queryKey: ['parents', 'students'] });
      queryClient.invalidateQueries({ queryKey: ['passes'] });
    },
    onError: (err) => {
      setLinkError(errorMessage(err));
      setLinkSuccess('');
    },
  });

  const handleLinkSubmit = (e) => {
    e.preventDefault();
    if (!newRegNo.trim()) return;
    linkMutation.mutate(newRegNo.trim().toUpperCase());
  };

  return (
    <div className="two-col">
      {/* Left Column: Linked Students & Link Form */}
      <section className="panel stack">
        <h2>My Linked Wards</h2>
        <p className="muted" style={{ fontSize: '0.9rem' }}>
          Students linked to your parent account. You can review and approve their outpasses.
        </p>

        {loadingStudents && <p className="muted">Loading linked students...</p>}

        {!loadingStudents && students.length === 0 && (
          <div className="empty" style={{ padding: '1rem' }}>
            <strong>No student linked yet!</strong>
            <p className="hint" style={{ marginTop: '0.4rem', marginBottom: 0 }}>
              Enter your ward's register number below to link accounts.
            </p>
          </div>
        )}

        <div className="list" style={{ gap: '0.75rem' }}>
          {students.map((s) => (
            <div
              key={s.userId}
              style={{
                border: '1px solid var(--line)',
                borderRadius: '8px',
                padding: '0.85rem',
                background: '#fafbfc',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <strong style={{ fontSize: '1.05rem' }}>{s.name}</strong>
                <span className="chip" style={{ fontWeight: 600 }}>{s.registerNumber}</span>
              </div>
              <div style={{ display: 'flex', gap: '0.8rem', marginTop: '0.35rem', fontSize: '0.88rem', color: 'var(--muted)' }}>
                <span>Hostel: {s.hostel}</span>
                <span>•</span>
                <span>Room: {s.room}</span>
              </div>
              {s.blacklisted && (
                <div style={{ marginTop: '0.4rem' }}>
                  <span className="chip chip-rejected">Blacklisted: {s.blacklistReason}</span>
                </div>
              )}
            </div>
          ))}
        </div>

        {/* Link Another Student Form */}
        <div style={{ marginTop: '1rem', paddingTop: '1rem', borderTop: '1px solid var(--line)' }}>
          <h3 style={{ fontSize: '1rem', marginBottom: '0.5rem' }}>Link Another Student</h3>
          <form onSubmit={handleLinkSubmit} className="stack" style={{ gap: '0.6rem' }}>
            <label>
              Student Register Number
              <input
                type="text"
                placeholder="e.g. REG1001"
                value={newRegNo}
                onChange={(e) => setNewRegNo(e.target.value)}
                required
              />
            </label>
            {linkError && <p className="error" style={{ fontSize: '0.88rem' }} role="alert">{linkError}</p>}
            {linkSuccess && <p style={{ color: 'var(--green)', fontSize: '0.88rem', fontWeight: 500 }}>{linkSuccess}</p>}
            <button
              type="submit"
              className="btn btn-quiet"
              disabled={linkMutation.isPending}
              style={{ justifyContent: 'center' }}
            >
              {linkMutation.isPending ? 'Linking...' : 'Link Student'}
            </button>
          </form>
        </div>
      </section>

      {/* Right Column: Pending Approvals & History */}
      <section className="stack">
        <div>
          <h2>Passes waiting for your approval</h2>
          {decide.isError && <p className="error" role="alert">{errorMessage(decide.error)}</p>}
          {loadingPasses && <p className="muted">Loading passes...</p>}
          {!loadingPasses && passes.length === 0 && (
            <p className="empty">No passes are waiting for your approval.</p>
          )}
          <div className="list">
            {passes.map((p) => (
              <PassCard key={p.id} pass={p} showStudent>
                <button
                  type="button"
                  className="btn btn-primary"
                  disabled={decide.isPending}
                  onClick={() => decide.mutate({ id: p.id, action: 'approve' })}
                >
                  Approve
                </button>
                <button
                  type="button"
                  className="btn btn-danger"
                  disabled={decide.isPending}
                  onClick={() => decide.mutate({ id: p.id, action: 'reject' })}
                >
                  Reject
                </button>
              </PassCard>
            ))}
          </div>
        </div>

        {/* Pass History */}
        {passHistory.length > 0 && (
          <div style={{ marginTop: '1.5rem' }}>
            <h2>Recent Passes for Your Wards</h2>
            <div className="list">
              {passHistory.map((p) => (
                <PassCard key={p.id} pass={p} showStudent />
              ))}
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
