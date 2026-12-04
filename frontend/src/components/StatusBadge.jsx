import { STATUS_LABEL, STATUS_TONE } from '../format.js';

export default function StatusBadge({ status }) {
  return <span className={`badge tone-${STATUS_TONE[status] || 'gray'}`}>{STATUS_LABEL[status] || status}</span>;
}
