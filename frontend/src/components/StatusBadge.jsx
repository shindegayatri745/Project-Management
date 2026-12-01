import React from 'react';
import { PRIORITY_COLORS, PROJECT_STATUS_COLORS, TASK_STATUS_COLORS } from '../utils/formatters';

export function PriorityBadge({ priority }) {
  const color = PRIORITY_COLORS[priority] || 'secondary';
  return <span className={`badge text-bg-${color}`}>{priority}</span>;
}

export function TaskStatusBadge({ status }) {
  const color = TASK_STATUS_COLORS[status] || 'secondary';
  return <span className={`badge text-bg-${color}`}>{status?.replace('_', ' ')}</span>;
}

export function ProjectStatusBadge({ status }) {
  const color = PROJECT_STATUS_COLORS[status] || 'secondary';
  return <span className={`badge text-bg-${color}`}>{status?.replace('_', ' ')}</span>;
}

export function LoadingSpinner({ message = 'Loading...' }) {
  return (
    <div className="d-flex justify-content-center align-items-center py-5 text-muted">
      <div className="spinner-border spinner-border-sm me-2" role="status" />
      <span>{message}</span>
    </div>
  );
}
