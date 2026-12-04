export const formatTime = (iso) =>
  iso
    ? new Date(iso).toLocaleString([], { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
    : '';

export const PASS_TYPES = {
  LOCAL: 'Local day pass',
  HOME: 'Home leave',
  EMERGENCY: 'Emergency leave',
  SPECIAL: 'Special or academic',
};

export const STATUS_LABEL = {
  PENDING: 'Waiting for approval',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Expired',
  OUT: 'Out',
  OVERDUE: 'Overdue',
  RETURNED: 'Returned',
  RETURNED_LATE: 'Returned late',
};

export const STATUS_TONE = {
  PENDING: 'amber',
  APPROVED: 'green',
  REJECTED: 'red',
  CANCELLED: 'gray',
  EXPIRED: 'gray',
  OUT: 'blue',
  OVERDUE: 'red',
  RETURNED: 'gray',
  RETURNED_LATE: 'amber',
};

export const ROLE_LABEL = {
  STUDENT: 'Student',
  PARENT: 'Parent',
  WARDEN: 'Warden',
  GUARD: 'Guard',
  ADMIN: 'Admin',
};
