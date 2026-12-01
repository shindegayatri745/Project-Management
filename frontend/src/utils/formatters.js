export const PRIORITY_COLORS = {
  LOW: 'secondary',
  MEDIUM: 'info',
  HIGH: 'warning',
  CRITICAL: 'danger',
};

export const TASK_STATUS_COLORS = {
  TO_DO: 'secondary',
  IN_PROGRESS: 'primary',
  IN_REVIEW: 'warning',
  COMPLETED: 'success',
};

export const PROJECT_STATUS_COLORS = {
  PLANNING: 'secondary',
  ACTIVE: 'primary',
  ON_HOLD: 'warning',
  COMPLETED: 'success',
  CANCELLED: 'danger',
};

export const formatDate = (dateStr) => {
  if (!dateStr) return '—';
  return new Date(dateStr).toLocaleDateString();
};

export const formatDateTime = (isoStr) => {
  if (!isoStr) return '—';
  return new Date(isoStr).toLocaleString();
};

export const formatBytes = (bytes) => {
  if (!bytes && bytes !== 0) return '—';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
};
