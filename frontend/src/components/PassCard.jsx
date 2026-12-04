import { openFile } from '../api.js';
import { PASS_TYPES, formatTime } from '../format.js';
import StatusBadge from './StatusBadge.jsx';

const WARDEN_TEXT = { PENDING: 'Warden: waiting', APPROVED: 'Warden: approved', REJECTED: 'Warden: rejected' };
const PARENT_TEXT = {
  PENDING: 'Parent: waiting',
  APPROVED: 'Parent: approved',
  REJECTED: 'Parent: rejected',
  NOT_REQUIRED: 'Parent: not needed',
  OVERRIDDEN: 'Parent: skipped by warden',
};

/** A pass drawn as a gate ticket: the stub carries the status, the body carries the details. */
export default function PassCard({ pass, showStudent = false, children }) {
  return (
    <article className={`ticket status-${pass.status}`}>
      <div className="stub">
        <span className="stub-type">{PASS_TYPES[pass.type]}</span>
        <span className="stub-id">Pass {pass.id}</span>
        <StatusBadge status={pass.status} />
      </div>

      <div className="ticket-body">
        {showStudent && (
          <header className="ticket-student">
            <strong>{pass.studentName}</strong>
            <span>{pass.registerNumber}</span>
            <span>{pass.hostel}, room {pass.room}</span>
          </header>
        )}
        <p className="reason">{pass.reason}</p>

        <dl className="times">
          <div><dt>Leaves</dt><dd>{formatTime(pass.plannedDeparture)}</dd></div>
          <div><dt>Back by</dt><dd>{formatTime(pass.plannedReturn)}</dd></div>
          {pass.exitAt && <div><dt>Left at</dt><dd>{formatTime(pass.exitAt)}</dd></div>}
          {pass.returnAt && <div><dt>Returned at</dt><dd>{formatTime(pass.returnAt)}</dd></div>}
        </dl>

        <div className="chips">
          <span className={`chip chip-${pass.wardenStatus.toLowerCase()}`}>{WARDEN_TEXT[pass.wardenStatus]}</span>
          <span className={`chip chip-${pass.parentStatus.toLowerCase()}`}>{PARENT_TEXT[pass.parentStatus]}</span>
          {pass.supportingDocFileId && (
            <button type="button" className="link-button" onClick={() => openFile(pass.supportingDocFileId)}>
              View document
            </button>
          )}
        </div>

        {pass.override && (
          <p className="override-note">
            <strong>Warden override.</strong> {pass.overrideReason}
          </p>
        )}

        {children && <div className="actions">{children}</div>}
      </div>
    </article>
  );
}
