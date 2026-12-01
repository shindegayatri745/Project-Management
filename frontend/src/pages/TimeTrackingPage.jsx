import React, { useCallback, useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner } from '../components/StatusBadge';
import { formatDate } from '../utils/formatters';

export default function TimeTrackingPage() {
  const { user } = useAuth();
  const [entries, setEntries] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [projects, setProjects] = useState([]);
  const [projectFilter, setProjectFilter] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [form, setForm] = useState({
    taskId: '',
    workDate: new Date().toISOString().slice(0, 10),
    startTime: '09:00',
    endTime: '11:00',
    description: '',
  });

  const loadEntries = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams({ size: 50 });
      if (projectFilter) params.append('projectId', projectFilter);
      if (startDate) params.append('startDate', startDate);
      if (endDate) params.append('endDate', endDate);
      const res = await api.get(`/time-entries?${params.toString()}`);
      setEntries(res.data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load time entries'));
    } finally {
      setLoading(false);
    }
  }, [projectFilter, startDate, endDate]);

  useEffect(() => {
    loadEntries();
  }, [loadEntries]);

  useEffect(() => {
    Promise.all([api.get('/tasks?size=100'), api.get('/projects?size=50')])
      .then(([tRes, pRes]) => {
        setTasks(tRes.data.content || []);
        setProjects(pRes.data.content || []);
      })
      .catch(() => {});
  }, []);

  const handleLogTime = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/time-entries', {
        taskId: Number(form.taskId),
        workDate: form.workDate,
        startTime: form.startTime,
        endTime: form.endTime,
        description: form.description,
      });
      setForm({ ...form, description: '' });
      loadEntries();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to log time'));
    }
  };

  const handleDelete = async (id) => {
    setError('');
    try {
      await api.delete(`/time-entries/${id}`);
      loadEntries();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete entry'));
    }
  };

  const totalHours = entries.reduce((sum, e) => sum + Number(e.totalHours || 0), 0);

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-4">
        <h4 className="fw-bold mb-0">Time Tracking</h4>
        <span className="badge text-bg-primary fs-6">Total Displayed: {totalHours.toFixed(2)}h</span>
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="pm-card p-3 mb-4">
        <h6 className="fw-bold mb-3">Log Working Hours</h6>
        <form className="row g-2 align-items-end" onSubmit={handleLogTime}>
          <div className="col-md-3">
            <label className="form-label small fw-semibold">Task</label>
            <select
              className="form-select form-select-sm"
              required
              value={form.taskId}
              onChange={(e) => setForm({ ...form, taskId: e.target.value })}
            >
              <option value="">Select task...</option>
              {tasks.map((t) => <option key={t.id} value={t.id}>{t.title} ({t.projectName})</option>)}
            </select>
          </div>
          <div className="col-md-2">
            <label className="form-label small fw-semibold">Work Date</label>
            <input
              type="date"
              className="form-control form-control-sm"
              required
              value={form.workDate}
              onChange={(e) => setForm({ ...form, workDate: e.target.value })}
            />
          </div>
          <div className="col-md-1">
            <label className="form-label small fw-semibold">Start</label>
            <input
              type="time"
              className="form-control form-control-sm"
              required
              value={form.startTime}
              onChange={(e) => setForm({ ...form, startTime: e.target.value })}
            />
          </div>
          <div className="col-md-1">
            <label className="form-label small fw-semibold">End</label>
            <input
              type="time"
              className="form-control form-control-sm"
              required
              value={form.endTime}
              onChange={(e) => setForm({ ...form, endTime: e.target.value })}
            />
          </div>
          <div className="col-md-3">
            <label className="form-label small fw-semibold">Description</label>
            <input
              className="form-control form-control-sm"
              placeholder="What did you work on?"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
            />
          </div>
          <div className="col-md-2">
            <button type="submit" className="btn btn-primary btn-sm w-100">Log Time</button>
          </div>
        </form>
      </div>

      <div className="pm-card p-3 mb-3">
        <div className="row g-2">
          <div className="col-md-4">
            <select
              className="form-select form-select-sm"
              value={projectFilter}
              onChange={(e) => setProjectFilter(e.target.value)}
            >
              <option value="">All Projects</option>
              {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
          </div>
          <div className="col-md-3">
            <input
              type="date"
              className="form-control form-control-sm"
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
            />
          </div>
          <div className="col-md-3">
            <input
              type="date"
              className="form-control form-control-sm"
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
            />
          </div>
        </div>
      </div>

      <div className="pm-card p-3">
        {loading ? (
          <LoadingSpinner />
        ) : entries.length === 0 ? (
          <div className="text-center text-muted py-4">No time entries recorded yet.</div>
        ) : (
          <div className="table-responsive">
            <table className="table table-hover align-middle mb-0">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Employee</th>
                  <th>Project</th>
                  <th>Task</th>
                  <th>Time</th>
                  <th>Hours</th>
                  <th>Description</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {entries.map((te) => (
                  <tr key={te.id}>
                    <td className="small">{formatDate(te.workDate)}</td>
                    <td className="small fw-semibold">{te.employeeName}</td>
                    <td className="small text-muted">{te.projectName}</td>
                    <td className="small">{te.taskTitle}</td>
                    <td className="small">{te.startTime} - {te.endTime}</td>
                    <td className="fw-bold">{te.totalHours}h</td>
                    <td className="small text-muted">{te.description || '—'}</td>
                    <td className="text-end">
                      {(user.role === 'ADMIN' || te.employeeId === user.id) && (
                        <button
                          className="btn btn-outline-danger btn-sm py-0 px-2"
                          onClick={() => handleDelete(te.id)}
                        >
                          &times;
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
