import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import api, { errorMessage } from '../api.js';
import { STATUS_LABEL } from '../format.js';
import PassCard from '../components/PassCard.jsx';
import StudentsPanel from '../components/StudentsPanel.jsx';

function OverrideBox({ pass, onSubmit, busy }) {
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState('');

  if (!open) {
    return (
      <button type="button" className="btn btn-quiet" onClick={() => setOpen(true)}>
        Approve without parent
      </button>
    );
  }
  return (
    <form
      className="override-form"
      onSubmit={(e) => {
        e.preventDefault();
        onSubmit(pass.id, reason);
      }}
    >
      <label>
        Reason for skipping the parent (required)
        <textarea rows="2" value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} required autoFocus />
      </label>
      <div className="row-actions">
        <button type="submit" className="btn btn-primary" disabled={busy || !reason.trim()}>Confirm override</button>
        <button type="button" className="btn btn-quiet" onClick={() => setOpen(false)}>Cancel</button>
      </div>
    </form>
  );
}

function PendingTab() {
  const queryClient = useQueryClient();
  const { data: passes = [], isLoading } = useQuery({
    queryKey: ['passes', 'pending'],
    queryFn: async () => (await api.get('/passes/pending')).data,
    refetchInterval: 30000,
  });

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: ['passes'] });
    queryClient.invalidateQueries({ queryKey: ['notifications'] });
  };

  const decide = useMutation({
    mutationFn: ({ id, action }) => api.post(`/passes/${id}/${action}`),
    onSuccess: refresh,
  });
  const override = useMutation({
    mutationFn: ({ id, reason }) => api.post(`/passes/${id}/override`, { reason }),
    onSuccess: refresh,
  });

  const error = decide.error || override.error;

  return (
    <section className="narrow">
      {error && <p className="error" role="alert">{errorMessage(error)}</p>}
      {isLoading && <p className="muted">Loading...</p>}
      {!isLoading && passes.length === 0 && <p className="empty">No passes are waiting for you.</p>}
      <div className="list">
        {passes.map((p) => (
          <PassCard key={p.id} pass={p} showStudent>
            <button type="button" className="btn btn-primary" disabled={decide.isPending} onClick={() => decide.mutate({ id: p.id, action: 'approve' })}>
              Approve
            </button>
            <button type="button" className="btn btn-danger" disabled={decide.isPending} onClick={() => decide.mutate({ id: p.id, action: 'reject' })}>
              Reject
            </button>
            {p.parentStatus === 'PENDING' && (
              <OverrideBox pass={p} busy={override.isPending} onSubmit={(id, reason) => override.mutate({ id, reason })} />
            )}
          </PassCard>
        ))}
      </div>
    </section>
  );
}

function AllTab() {
  const [status, setStatus] = useState('');
  const { data: passes = [], isLoading } = useQuery({
    queryKey: ['passes', 'all', status],
    queryFn: async () => (await api.get('/passes', { params: status ? { status } : {} })).data,
    refetchInterval: 30000,
  });

  return (
    <section className="narrow">
      <label className="inline-field">
        Show
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">Latest 100 passes</option>
          {Object.entries(STATUS_LABEL).map(([value, label]) => (
            <option key={value} value={value}>{label}</option>
          ))}
        </select>
      </label>
      {isLoading && <p className="muted">Loading...</p>}
      {!isLoading && passes.length === 0 && <p className="empty">No passes match this filter.</p>}
      <div className="list">
        {passes.map((p) => <PassCard key={p.id} pass={p} showStudent />)}
      </div>
    </section>
  );
}

const TABS = [
  ['pending', 'Waiting for you'],
  ['all', 'All passes'],
  ['students', 'Students'],
];

export default function WardenDashboard() {
  const [tab, setTab] = useState('pending');
  return (
    <div>
      <div className="tabs" role="tablist">
        {TABS.map(([key, label]) => (
          <button key={key} type="button" role="tab" aria-selected={tab === key} className={tab === key ? 'tab active' : 'tab'} onClick={() => setTab(key)}>
            {label}
          </button>
        ))}
      </div>
      {tab === 'pending' && <PendingTab />}
      {tab === 'all' && <AllTab />}
      {tab === 'students' && <StudentsPanel />}
    </div>
  );
}
