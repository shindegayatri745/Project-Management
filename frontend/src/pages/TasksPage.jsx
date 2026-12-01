import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { extractErrorMessage } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner, PriorityBadge, TaskStatusBadge } from '../components/StatusBadge';
import { formatDate } from '../utils/formatters';

export default function TasksPage() {
  const { user } = useAuth();
  const canManage = user.role === 'ADMIN' || user.role === 'PROJECT_MANAGER';

  const [tasks, setTasks] = useState([]);
  const [projects, setProjects] = useState([]);
  const [members, setMembers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [projectId, setProjectId] = useState('');
  const [status, setStatus] = useState('');
  const [priority, setPriority] = useState('');
  const [search, setSearch] = useState('');
  const [overdueOnly, setOverdueOnly] = useState(false);

  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState({
    projectId: '',
    title: '',
    description: '',
    assigneeId: '',
    priority: 'MEDIUM',
    startDate: '',
    dueDate: '',
    estimatedHours: '',
  });

  const loadTasks = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams({ size: 50 });
      if (projectId) params.append('projectId', projectId);
      if (status) params.append('status', status);
      if (priority) params.append('priority', priority);
      if (search.trim()) params.append('search', search.trim());
      if (overdueOnly) params.append('overdueOnly', 'true');
      const res = await api.get(`/tasks?${params.toString()}`);
      setTasks(res.data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load tasks'));
    } finally {
      setLoading(false);
    }
  }, [projectId, status, priority, search, overdueOnly]);

  useEffect(() => {
    loadTasks();
  }, [loadTasks]);

  useEffect(() => {
    api.get('/projects?size=50').then((res) => setProjects(res.data.content || [])).catch(() => {});
  }, []);

  useEffect(() => {
    if (form.projectId) {
      api.get(`/projects/${form.projectId}/members`)
        .then((res) => setMembers(res.data || []))
        .catch(() => setMembers([]));
    } else {
      setMembers([]);
    }
  }, [form.projectId]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/tasks', {
        projectId: Number(form.projectId),
        title: form.title,
        description: form.description,
        assigneeId: form.assigneeId ? Number(form.assigneeId) : null,
        priority: form.priority,
        startDate: form.startDate || null,
        dueDate: form.dueDate || null,
        estimatedHours: form.estimatedHours ? Number(form.estimatedHours) : null,
      });
      setShowModal(false);
      setForm({
        projectId: '',
        title: '',
        description: '',
        assigneeId: '',
        priority: 'MEDIUM',
        startDate: '',
        dueDate: '',
        estimatedHours: '',
      });
      loadTasks();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to create task'));
    }
  };

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-4">
        <h4 className="fw-bold mb-0">Tasks</h4>
        {canManage && (
          <button className="btn btn-primary btn-sm" onClick={() => setShowModal(true)}>
            <i className="bi bi-plus-lg me-1"></i> Create Task
          </button>
        )}
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="pm-card p-3 mb-3">
        <div className="row g-2 align-items-center">
          <div className="col-md-3">
            <input
              className="form-control form-control-sm"
              placeholder="Search tasks..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <div className="col-md-3">
            <select className="form-select form-select-sm" value={projectId} onChange={(e) => setProjectId(e.target.value)}>
              <option value="">All Projects</option>
              {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
          </div>
          <div className="col-md-2">
            <select className="form-select form-select-sm" value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="TO_DO">TO_DO</option>
              <option value="IN_PROGRESS">IN_PROGRESS</option>
              <option value="IN_REVIEW">IN_REVIEW</option>
              <option value="COMPLETED">COMPLETED</option>
            </select>
          </div>
          <div className="col-md-2">
            <select className="form-select form-select-sm" value={priority} onChange={(e) => setPriority(e.target.value)}>
              <option value="">All Priorities</option>
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="CRITICAL">CRITICAL</option>
            </select>
          </div>
          <div className="col-md-2">
            <div className="form-check form-check-sm">
              <input
                type="checkbox"
                className="form-check-input"
                id="overdueOnly"
                checked={overdueOnly}
                onChange={(e) => setOverdueOnly(e.target.checked)}
              />
              <label className="form-check-label small" htmlFor="overdueOnly">Overdue only</label>
            </div>
          </div>
        </div>
      </div>

      <div className="pm-card p-3">
        {loading ? (
          <LoadingSpinner />
        ) : tasks.length === 0 ? (
          <div className="text-center text-muted py-4">No tasks match your filters.</div>
        ) : (
          <div className="table-responsive">
            <table className="table table-hover align-middle mb-0">
              <thead>
                <tr>
                  <th>Task</th>
                  <th>Project</th>
                  <th>Assignee</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Due Date</th>
                </tr>
              </thead>
              <tbody>
                {tasks.map((t) => (
                  <tr key={t.id}>
                    <td>
                      <Link to={`/tasks/${t.id}`} className="fw-semibold text-decoration-none">{t.title}</Link>
                      {t.overdue && <span className="badge text-bg-danger ms-2">Overdue</span>}
                    </td>
                    <td className="small text-muted">{t.projectName}</td>
                    <td className="small">{t.assigneeName || 'Unassigned'}</td>
                    <td><PriorityBadge priority={t.priority} /></td>
                    <td><TaskStatusBadge status={t.status} /></td>
                    <td className="small text-muted">{formatDate(t.dueDate)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog">
            <form className="modal-content" onSubmit={handleCreate}>
              <div className="modal-header">
                <h5 className="modal-title">Create Task</h5>
                <button type="button" className="btn-close" onClick={() => setShowModal(false)} />
              </div>
              <div className="modal-body">
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Project</label>
                  <select
                    className="form-select"
                    required
                    value={form.projectId}
                    onChange={(e) => setForm({ ...form, projectId: e.target.value, assigneeId: '' })}
                  >
                    <option value="">Select project...</option>
                    {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                  </select>
                </div>
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Title</label>
                  <input
                    className="form-control"
                    required
                    value={form.title}
                    onChange={(e) => setForm({ ...form, title: e.target.value })}
                  />
                </div>
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Description</label>
                  <textarea
                    className="form-control"
                    rows={2}
                    value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })}
                  />
                </div>
                <div className="row g-2 mb-3">
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Assignee</label>
                    <select
                      className="form-select"
                      value={form.assigneeId}
                      onChange={(e) => setForm({ ...form, assigneeId: e.target.value })}
                    >
                      <option value="">Unassigned</option>
                      {members.map((m) => <option key={m.userId} value={m.userId}>{m.fullName}</option>)}
                    </select>
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Priority</label>
                    <select
                      className="form-select"
                      value={form.priority}
                      onChange={(e) => setForm({ ...form, priority: e.target.value })}
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </select>
                  </div>
                </div>
                <div className="row g-2">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Start Date</label>
                    <input
                      type="date"
                      className="form-control"
                      value={form.startDate}
                      onChange={(e) => setForm({ ...form, startDate: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Due Date</label>
                    <input
                      type="date"
                      className="form-control"
                      value={form.dueDate}
                      onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Est. Hours</label>
                    <input
                      type="number"
                      step="0.25"
                      min="0.25"
                      className="form-control"
                      value={form.estimatedHours}
                      onChange={(e) => setForm({ ...form, estimatedHours: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setShowModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Create Task</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
