import { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import api, { errorMessage } from '../api.js';
import { PASS_TYPES, formatTime } from '../format.js';
import AuthImage from '../components/AuthImage.jsx';
import StatusBadge from '../components/StatusBadge.jsx';

export default function GuardDashboard() {
  const [registerNumber, setRegisterNumber] = useState('');
  const [found, setFound] = useState(null);
  const [done, setDone] = useState(null);

  const lookup = useMutation({
    mutationFn: async (reg) => (await api.post('/gate/lookup', { registerNumber: reg })).data,
    onSuccess: (data) => {
      setFound(data);
      setDone(null);
    },
    onError: () => setFound(null),
  });

  const confirm = useMutation({
    mutationFn: async (passId) => (await api.post('/gate/confirm', { passId })).data,
    onSuccess: (data) => {
      setDone({ ...data, name: found.studentName });
      setFound(null);
      setRegisterNumber('');
    },
  });

  const submit = (e) => {
    e.preventDefault();
    confirm.reset();
    lookup.mutate(registerNumber);
  };

  const isExit = found?.action === 'EXIT';
  const blocked = isExit && found?.blacklisted;

  return (
    <div className="narrow">
      <h2>Gate</h2>
      <form onSubmit={submit} className="gate-form">
        <label>
          Register number
          <input value={registerNumber} onChange={(e) => setRegisterNumber(e.target.value)} placeholder="REG1001" required autoFocus autoComplete="off" />
        </label>
        <button type="submit" className="btn btn-primary" disabled={lookup.isPending}>Find pass</button>
      </form>

      {lookup.isError && <p className="error" role="alert">{errorMessage(lookup.error)}</p>}
      {confirm.isError && <p className="error" role="alert">{errorMessage(confirm.error)}</p>}

      {done && (
        <div className="done" role="status">
          <strong>{done.message}</strong>
          <span>{done.name} at {formatTime(done.at)}</span>
        </div>
      )}

      {found && (
        <article className="gate-card">
          <AuthImage fileId={found.photoFileId} name={found.studentName} className="photo-lg" />
          <div className="gate-details">
            <h3>{found.studentName}</h3>
            <p className="muted">{found.registerNumber}, {found.hostel}, room {found.room}</p>
            <p>
              {PASS_TYPES[found.passType]} <StatusBadge status={found.status} />
            </p>
            <p>{found.reason}</p>
            <p className="muted">
              Leaves {formatTime(found.plannedDeparture)}. Back by {formatTime(found.plannedReturn)}.
            </p>
            {found.blacklisted && (
              <p className="error">Blacklisted: {found.blacklistReason}. {isExit ? 'Do not let this student out.' : 'Record the return.'}</p>
            )}
            <button type="button" className="btn btn-primary btn-big" disabled={confirm.isPending || blocked} onClick={() => confirm.mutate(found.passId)}>
              {isExit ? 'Confirm exit' : 'Confirm return'}
            </button>
          </div>
        </article>
      )}
    </div>
  );
}
