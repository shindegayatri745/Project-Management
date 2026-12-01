import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { extractErrorMessage } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner, PriorityBadge, ProjectStatusBadge } from '../components/StatusBadge';
import { formatDate } from '../utils/formatters';

export default function ProjectsPage() {
  const { user } = useAuth();
  const canManage = user.role === 'ADMIN' || user.role === 'PROJECT_MANAGER';

  const [projects, setProjects] = useState([]);
  const [managers, setManagers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({
    name: '',
    description: '',
    startDate: new Date().toISOString().slice(0, 10),
    endDate: '',
    priority: 'MEDIUM',
    status: 'PLANNING',
    managerId: '',
  });

  const loadProjects = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams({ size: 50 });
      if (search.trim()) params.append('search', search.trim());
      if (statusFilter) params.append('status', statusFilter);
      const res = await api.get(`/projects?${params.toString()}`);
      setProjects(res.data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load projects'));
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter]);

  useEffect(() => {
    loadProjects();
  }, [loadProjects]);

  useEffect(() => {
    if (user.role === 'ADMIN') {
      api.get('/users?role=PROJECT_MANAGER&active=true&size=50')
        .then((res) => setManagers(res.data.content || []))
        .catch(() => {});
    }
  }, [user.role]);

  const openCreate = () => {
    setEditing(null);
    setForm({
      name: '',
      description: '',
      startDate: new Date().toISOString().slice(0, 10),
      endDate: '',
      priority: 'MEDIUM',
      status: 'ACTIVE',
      managerId: '',
    });
    setShowModal(true);
  };

  const openEdit = (p) => {
    setEditing(p);
    setForm({
      name: p.name,
      description: p.description || '',
      startDate: p.startDate,
      endDate: p.endDate || '',
      priority: p.priority,
      status: p.status,
      managerId: p.managerId || '',
    });
    setShowModal(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    const payload = {
      ...form,
      endDate: form.endDate || null,
      managerId: form.managerId ? Number(form.managerId) : null,
    };
    try {
      if (editing) {
        await api.put(`/projects/${editing.id}`, payload);
      } else {
        await api.post('/projects', payload);
      }
      setShowModal(false);
      loadProjects();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save project'));
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this project?')) return;
    setError('');
    try {
      await api.delete(`/projects/${id}`);
      loadProjects();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete project'));
    }
  };

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-4">
        <h4 className="fw-bold mb-0">Projects</h4>
        {canManage && (
          <button className="btn btn-primary btn-sm" onClick={openCreate}>
            <i className="bi bi-plus-lg me-1"></i> Create Project
          </button>
        )}
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="pm-card p-3 mb-3">
        <div className="row g-2">
          <div className="col-md-6">
            <input
              type="text"
              className="form-control form-control-sm"
              placeholder="Search projects..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <div className="col-md-3">
            <select
              className="form-select form-select-sm"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
            >
              <option value="">All Statuses</option>
              <option value="PLANNING">PLANNING</option>
              <option value="ACTIVE">ACTIVE</option>
              <option value="ON_HOLD">ON_HOLD</option>
              <option value="COMPLETED">COMPLETED</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : projects.length === 0 ? (
        <div className="pm-card p-5 text-center text-muted">No projects found.</div>
      ) : (
        <div className="row g-3">
          {projects.map((p) => (
            <div key={p.id} className="col-md-6 col-xl-4">
              <div className="pm-card p-3 h-100 d-flex flex-column">
                <div className="d-flex justify-content-between align-items-start mb-2">
                  <Link to={`/projects/${p.id}`} className="fw-bold fs-6 text-decoration-none">
                    {p.name}
                  </Link>
                  <PriorityBadge priority={p.priority} />
                </div>
                <p className="text-muted small flex-grow-1 mb-3">
                  {p.description || 'No description provided.'}
                </p>
                <div className="mb-2">
                  <div className="d-flex justify-content-between small mb-1">
                    <ProjectStatusBadge status={p.status} />
                    <span className="fw-semibold">{p.progressPercentage}% ({p.completedTasks}/{p.totalTasks})</span>
                  </div>
                  <div className="progress" style={{ height: 8 }}>
                    <div className="progress-bar bg-success" style={{ width: `${p.progressPercentage}%` }} />
                  </div>
                </div>
                <div className="d-flex justify-content-between align-items-center border-top pt-2 mt-2 small text-muted">
                  <span>PM: {p.managerName}</span>
                  <span>Due: {formatDate(p.endDate)}</span>
                </div>
                {canManage && (user.role === 'ADMIN' || p.managerId === user.id) && (
                  <div className="d-flex gap-2 mt-2">
                    <button className="btn btn-outline-primary btn-sm flex-grow-1" onClick={() => openEdit(p)}>
                      Edit
                    </button>
                    <button className="btn btn-outline-danger btn-sm" onClick={() => handleDelete(p.id)}>
                      <i className="bi bi-trash"></i>
                    </button>
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {showModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog">
            <form className="modal-content" onSubmit={handleSave}>
              <div className="modal-header">
                <h5 className="modal-title">{editing ? 'Edit Project' : 'Create Project'}</h5>
                <button type="button" className="btn-close" onClick={() => setShowModal(false)} />
              </div>
              <div className="modal-body">
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Project Name</label>
                  <input
                    className="form-control"
                    required
                    value={form.name}
                    onChange={(e) => setForm({ ...form, name: e.target.value })}
                  />
                </div>
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Description</label>
                  <textarea
                    className="form-control"
                    rows={3}
                    value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })}
                  />
                </div>
                <div className="row g-2 mb-3">
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Start Date</label>
                    <input
                      type="date"
                      className="form-control"
                      required
                      value={form.startDate}
                      onChange={(e) => setForm({ ...form, startDate: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Target End Date</label>
                    <input
                      type="date"
                      className="form-control"
                      value={form.endDate}
                      onChange={(e) => setForm({ ...form, endDate: e.target.value })}
                    />
                  </div>
                </div>
                <div className="row g-2 mb-3">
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
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Status</label>
                    <select
                      className="form-select"
                      value={form.status}
                      onChange={(e) => setForm({ ...form, status: e.target.value })}
                    >
                      <option value="PLANNING">PLANNING</option>
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="ON_HOLD">ON_HOLD</option>
                      <option value="COMPLETED">COMPLETED</option>
                      <option value="CANCELLED">CANCELLED</option>
                    </select>
                  </div>
                </div>
                {user.role === 'ADMIN' && managers.length > 0 && (
                  <div className="mb-3">
                    <label className="form-label small fw-semibold">Project Manager</label>
                    <select
                      className="form-select"
                      value={form.managerId}
                      onChange={(e) => setForm({ ...form, managerId: e.target.value })}
                    >
                      <option value="">Assign to self</option>
                      {managers.map((m) => (
                        <option key={m.id} value={m.id}>{m.fullName} ({m.email})</option>
                      ))}
                    </select>
                  </div>
                )}
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setShowModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Save Project</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
