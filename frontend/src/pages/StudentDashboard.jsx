import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import api, { errorMessage } from '../api.js';
import { PASS_TYPES } from '../format.js';
import PassCard from '../components/PassCard.jsx';

const WHO_APPROVES = {
  LOCAL: 'The warden approves this pass.',
  HOME: 'Both your parent and the warden must approve this pass.',
  EMERGENCY: 'Both your parent and the warden must approve this pass.',
  SPECIAL: 'The warden approves this pass. Attach a supporting document.',
};

const EMPTY = { type: 'LOCAL', reason: '', departure: '', returnAt: '', file: null };

export default function StudentDashboard() {
  const queryClient = useQueryClient();
  const [form, setForm] = useState(EMPTY);
  const [fileKey, setFileKey] = useState(0);
  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  // 1. Fetch student passes
  const { data: passes = [], isLoading } = useQuery({
    queryKey: ['passes', 'mine'],
    queryFn: async () => (await api.get('/passes/mine')).data,
    refetchInterval: 30000,
  });

  // 2. Fetch student profile
  const { data: profile } = useQuery({
    queryKey: ['students', 'me'],
    queryFn: async () => (await api.get('/students/me')).data,
  });

  // 3. Fetch linked parents
  const { data: parents = [] } = useQuery({
    queryKey: ['students', 'my-parents'],
    queryFn: async () => (await api.get('/students/me/parents')).data,
  });

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: ['passes'] });
    queryClient.invalidateQueries({ queryKey: ['notifications'] });
  };

  const create = useMutation({
    mutationFn: async (f) => {
      let supportingDocFileId = null;
      if (f.file) {
        const body = new FormData();
        body.append('file', f.file);
        supportingDocFileId = (await api.post('/files', body)).data.id;
      }
      return api.post('/passes', {
        type: f.type,
        reason: f.reason,
        plannedDeparture: new Date(f.departure).toISOString(),
        plannedReturn: new Date(f.returnAt).toISOString(),
        supportingDocFileId,
      });
    },
    onSuccess: () => {
      setForm(EMPTY);
      setFileKey((k) => k + 1);
      refresh();
    },
  });

  const cancel = useMutation({
    mutationFn: (id) => api.post(`/passes/${id}/cancel`),
    onSuccess: refresh,
  });

  const submit = (e) => {
    e.preventDefault();
    create.mutate(form);
  };

  return (
    <div className="two-col">
      <div className="stack">
        {/* Student Profile & Linked Parent Info */}
        <section className="panel" style={{ padding: '1rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <span className="muted" style={{ fontSize: '0.8rem', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
                Student Profile
              </span>
              <h3 style={{ margin: '0.2rem 0' }}>{profile?.name}</h3>
            </div>
            {profile?.registerNumber && (
              <span className="chip" style={{ fontWeight: 600, fontSize: '0.9rem' }}>
                {profile.registerNumber}
              </span>
            )}
          </div>

          <div style={{ display: 'flex', gap: '0.8rem', fontSize: '0.88rem', color: 'var(--muted)', marginTop: '0.2rem' }}>
            <span>Hostel: {profile?.hostel || '—'}</span>
            <span>•</span>
            <span>Room: {profile?.room || '—'}</span>
          </div>

          <div style={{ marginTop: '0.8rem', paddingTop: '0.8rem', borderTop: '1px solid var(--line)' }}>
            <span style={{ fontSize: '0.85rem', fontWeight: 500, display: 'block', marginBottom: '0.3rem' }}>
              Linked Guardian / Parent:
            </span>
            {parents.length > 0 ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.3rem' }}>
                {parents.map((p) => (
                  <span key={p.userId} className="chip chip-approved" style={{ width: 'fit-content' }}>
                    {p.name} ({p.email})
                  </span>
                ))}
              </div>
            ) : (
              <p className="hint" style={{ color: 'var(--amber)', margin: 0, fontSize: '0.85rem' }}>
                No parent account is linked yet. Tell your parent to register using your register number: <strong>{profile?.registerNumber}</strong>
              </p>
            )}
          </div>
        </section>

        {/* Request Pass Form */}
        <section className="panel">
          <h2>Request a pass</h2>
          <form onSubmit={submit} className="stack">
            <label>
              Type of pass
              <select value={form.type} onChange={set('type')}>
                {Object.entries(PASS_TYPES).map(([value, label]) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>
            </label>
            <p className="hint">{WHO_APPROVES[form.type]}</p>

            <label>
              Reason
              <textarea rows="3" value={form.reason} onChange={set('reason')} maxLength={500} required />
            </label>

            <div className="row">
              <label>
                Leaving
                <input type="datetime-local" value={form.departure} onChange={set('departure')} required />
              </label>
              <label>
                Back by
                <input type="datetime-local" value={form.returnAt} onChange={set('returnAt')} required />
              </label>
            </div>

            <label>
              Supporting document {form.type === 'SPECIAL' ? '(required)' : '(optional)'}
              <input
                key={fileKey}
                type="file"
                accept="image/jpeg,image/png,application/pdf"
                required={form.type === 'SPECIAL'}
                onChange={(e) => setForm({ ...form, file: e.target.files[0] || null })}
              />
              <span className="hint">JPEG, PNG or PDF, up to 2 MB.</span>
            </label>

            {create.isError && <p className="error" role="alert">{errorMessage(create.error)}</p>}
            <button type="submit" className="btn btn-primary" disabled={create.isPending}>
              {create.isPending ? 'Sending...' : 'Send request'}
            </button>
          </form>
        </section>
      </div>

      <section>
        <h2>Your passes</h2>
        {cancel.isError && <p className="error" role="alert">{errorMessage(cancel.error)}</p>}
        {isLoading && <p className="muted">Loading...</p>}
        {!isLoading && passes.length === 0 && <p className="empty">You have not requested any passes yet.</p>}
        <div className="list">
          {passes.map((p) => (
            <PassCard key={p.id} pass={p}>
              {(p.status === 'PENDING' || p.status === 'APPROVED') && (
                <button type="button" className="btn btn-quiet" disabled={cancel.isPending} onClick={() => cancel.mutate(p.id)}>
                  Cancel pass
                </button>
              )}
            </PassCard>
          ))}
        </div>
      </section>
    </div>
  );
}
