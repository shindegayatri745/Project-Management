import React, { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api, { extractErrorMessage } from '../services/api';
import { LoadingSpinner, PriorityBadge } from '../components/StatusBadge';
import { formatDate } from '../utils/formatters';

const COLUMNS = [
  { key: 'TO_DO', label: 'To Do', badge: 'secondary' },
  { key: 'IN_PROGRESS', label: 'In Progress', badge: 'primary' },
  { key: 'IN_REVIEW', label: 'In Review', badge: 'warning' },
  { key: 'COMPLETED', label: 'Completed', badge: 'success' },
];

export default function KanbanBoardPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [projectId, setProjectId] = useState(searchParams.get('projectId') || '');
  const [projects, setProjects] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [dragOverCol, setDragOverCol] = useState('');

  const loadTasks = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams({ size: 100 });
      if (projectId) params.append('projectId', projectId);
      const res = await api.get(`/tasks?${params.toString()}`);
      setTasks(res.data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load Kanban tasks'));
    } finally {
      setLoading(false);
    }
  }, [projectId]);

  useEffect(() => {
    api.get('/projects?size=50').then((res) => setProjects(res.data.content || [])).catch(() => {});
  }, []);

  useEffect(() => {
    loadTasks();
  }, [loadTasks]);

  const handleProjectFilterChange = (val) => {
    setProjectId(val);
    if (val) setSearchParams({ projectId: val });
    else setSearchParams({});
  };

  const handleDragStart = (e, taskId) => {
    e.dataTransfer.setData('text/plain', String(taskId));
  };

  const handleDrop = async (e, targetStatus) => {
    e.preventDefault();
    setDragOverCol('');
    const taskId = Number(e.dataTransfer.getData('text/plain'));
    const task = tasks.find((t) => t.id === taskId);
    if (!task || task.status === targetStatus) return;

    setError('');
    try {
      const res = await api.patch(`/tasks/${taskId}/status`, { status: targetStatus });
      setTasks((prev) => prev.map((t) => (t.id === taskId ? res.data : t)));
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to move task'));
    }
  };

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
        <div>
          <h4 className="fw-bold mb-0">Kanban Board</h4>
          <p className="text-muted small mb-0">Drag and drop tasks across columns to update workflow status</p>
        </div>
        <select
          className="form-select form-select-sm"
          style={{ maxWidth: 240 }}
          value={projectId}
          onChange={(e) => handleProjectFilterChange(e.target.value)}
        >
          <option value="">All Accessible Projects</option>
          {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
        </select>
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      {loading ? (
        <LoadingSpinner message="Loading board..." />
      ) : (
        <div className="row g-3">
          {COLUMNS.map((col) => {
            const colTasks = tasks.filter((t) => t.status === col.key);
            return (
              <div key={col.key} className="col-md-6 col-xl-3">
                <div
                  className={`kanban-column ${dragOverCol === col.key ? 'drag-over' : ''}`}
                  onDragOver={(e) => {
                    e.preventDefault();
                    setDragOverCol(col.key);
                  }}
                  onDragLeave={() => setDragOverCol('')}
                  onDrop={(e) => handleDrop(e, col.key)}
                >
                  <div className="d-flex justify-content-between align-items-center mb-3">
                    <span className="fw-bold small text-uppercase">{col.label}</span>
                    <span className={`badge rounded-pill text-bg-${col.badge}`}>{colTasks.length}</span>
                  </div>

                  {colTasks.length === 0 ? (
                    <div className="text-center text-muted small py-4">No tasks</div>
                  ) : (
                    colTasks.map((task) => (
                      <div
                        key={task.id}
                        className="kanban-card"
                        draggable
                        onDragStart={(e) => handleDragStart(e, task.id)}
                      >
                        <div className="d-flex justify-content-between align-items-start mb-2">
                          <PriorityBadge priority={task.priority} />
                          {task.overdue && <span className="badge text-bg-danger">Overdue</span>}
                        </div>
                        <Link
                          to={`/tasks/${task.id}`}
                          className="fw-semibold text-dark text-decoration-none d-block mb-1"
                        >
                          {task.title}
                        </Link>
                        <div className="small text-muted mb-2">{task.projectName}</div>
                        <div className="d-flex justify-content-between align-items-center small text-muted border-top pt-2">
                          <span><i className="bi bi-person me-1"></i>{task.assigneeName || 'Unassigned'}</span>
                          <span>{formatDate(task.dueDate)}</span>
                        </div>
                      </div>
                    ))
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
