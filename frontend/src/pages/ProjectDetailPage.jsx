import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { extractErrorMessage } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner, PriorityBadge, ProjectStatusBadge, TaskStatusBadge } from '../components/StatusBadge';
import { formatDate, formatDateTime } from '../utils/formatters';

export default function ProjectDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const [project, setProject] = useState(null);
  const [members, setMembers] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [activity, setActivity] = useState([]);
  const [analytics, setAnalytics] = useState(null);
  const [allUsers, setAllUsers] = useState([]);
  const [selectedUserId, setSelectedUserId] = useState('');
  const [projectRole, setProjectRole] = useState('DEVELOPER');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const canManage = project && (user.role === 'ADMIN' || project.managerId === user.id);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [projRes, memRes, taskRes, actRes] = await Promise.all([
        api.get(`/projects/${id}`),
        api.get(`/projects/${id}/members`),
        api.get(`/tasks?projectId=${id}&size=50`),
        api.get(`/projects/${id}/activity?size=20`),
      ]);
      setProject(projRes.data);
      setMembers(memRes.data || []);
      setTasks(taskRes.data.content || []);
      setActivity(actRes.data.content || []);

      if (user.role === 'ADMIN' || projRes.data.managerId === user.id) {
        const [anRes, usersRes] = await Promise.all([
          api.get(`/analytics/projects/${id}`),
          api.get('/users?active=true&size=100'),
        ]);
        setAnalytics(anRes.data);
        setAllUsers(usersRes.data.content || []);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load project details'));
    } finally {
      setLoading(false);
    }
  }, [id, user]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleAddMember = async (e) => {
    e.preventDefault();
    if (!selectedUserId) return;
    setError('');
    try {
      await api.post(`/projects/${id}/members`, {
        userId: Number(selectedUserId),
        projectRole,
      });
      setSelectedUserId('');
      loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to add member'));
    }
  };

  const handleRemoveMember = async (userId) => {
    setError('');
    try {
      await api.delete(`/projects/${id}/members/${userId}`);
      loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to remove member'));
    }
  };

  if (loading) return <LoadingSpinner />;
  if (!project) return <div className="alert alert-danger">{error || 'Project not found'}</div>;

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
        <div>
          <Link to="/projects" className="small text-decoration-none">&larr; Back to Projects</Link>
          <h4 className="fw-bold mt-1 mb-0">{project.name}</h4>
        </div>
        <div className="d-flex gap-2 align-items-center">
          <PriorityBadge priority={project.priority} />
          <ProjectStatusBadge status={project.status} />
          <Link to={`/kanban?projectId=${project.id}`} className="btn btn-primary btn-sm">
            <i className="bi bi-kanban me-1"></i> Kanban Board
          </Link>
        </div>
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="row g-3 mb-4">
        <div className="col-lg-8">
          <div className="pm-card p-3 h-100">
            <h6 className="fw-bold">Overview</h6>
            <p className="text-muted small">{project.description || 'No description.'}</p>
            <div className="row g-2 small mb-3">
              <div className="col-sm-4"><strong>Manager:</strong> {project.managerName}</div>
              <div className="col-sm-4"><strong>Start:</strong> {formatDate(project.startDate)}</div>
              <div className="col-sm-4"><strong>Deadline:</strong> {formatDate(project.endDate)}</div>
            </div>
            <div className="d-flex justify-content-between small mb-1">
              <span>Completion Progress</span>
              <span className="fw-bold">{project.progressPercentage}% ({project.completedTasks}/{project.totalTasks} tasks)</span>
            </div>
            <div className="progress" style={{ height: 10 }}>
              <div className="progress-bar bg-success" style={{ width: `${project.progressPercentage}%` }} />
            </div>
          </div>
        </div>

        <div className="col-lg-4">
          <div className="pm-card p-3 h-100">
            <h6 className="fw-bold mb-2">Team Members ({members.length})</h6>
            {canManage && (
              <form className="d-flex gap-1 mb-3" onSubmit={handleAddMember}>
                <select
                  className="form-select form-select-sm"
                  value={selectedUserId}
                  onChange={(e) => setSelectedUserId(e.target.value)}
                >
                  <option value="">Select user...</option>
                  {allUsers
                    .filter((u) => !members.some((m) => m.userId === u.id))
                    .map((u) => (
                      <option key={u.id} value={u.id}>{u.fullName}</option>
                    ))}
                </select>
                <input
                  className="form-control form-control-sm"
                  style={{ maxWidth: 95 }}
                  value={projectRole}
                  onChange={(e) => setProjectRole(e.target.value)}
                  placeholder="Role"
                />
                <button className="btn btn-primary btn-sm" type="submit">Add</button>
              </form>
            )}
            {members.length === 0 ? (
              <p className="text-muted small mb-0">No team members added yet.</p>
            ) : (
              <ul className="list-group list-group-flush">
                {members.map((m) => (
                  <li key={m.id} className="list-group-item px-0 py-2 d-flex justify-content-between align-items-center">
                    <div>
                      <div className="small fw-semibold">{m.fullName}</div>
                      <div className="text-muted" style={{ fontSize: '0.75rem' }}>{m.projectRole}</div>
                    </div>
                    {canManage && (
                      <button
                        className="btn btn-outline-danger btn-sm py-0 px-2"
                        onClick={() => handleRemoveMember(m.userId)}
                      >
                        &times;
                      </button>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>

      {analytics && analytics.employeeWorkload?.length > 0 && (
        <div className="pm-card p-3 mb-4">
          <h6 className="fw-bold mb-3">Employee Workload &amp; Time ({analytics.totalLoggedHours}h logged)</h6>
          <div className="table-responsive">
            <table className="table table-sm mb-0">
              <thead>
                <tr><th>Employee</th><th>Department</th><th>Active Tasks</th><th>Overdue</th></tr>
              </thead>
              <tbody>
                {analytics.employeeWorkload.map((w) => (
                  <tr key={w.employeeId}>
                    <td className="fw-semibold">{w.employeeName}</td>
                    <td className="small text-muted">{w.department || '—'}</td>
                    <td>{w.activeTasksCount}</td>
                    <td className={w.overdueTasksCount > 0 ? 'text-danger fw-bold' : ''}>{w.overdueTasksCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div className="row g-3">
        <div className="col-lg-7">
          <div className="pm-card p-3 h-100">
            <h6 className="fw-bold mb-3">Project Tasks ({tasks.length})</h6>
            {tasks.length === 0 ? (
              <p className="text-muted small mb-0">No tasks created yet.</p>
            ) : (
              <div className="table-responsive">
                <table className="table table-sm align-middle mb-0">
                  <thead>
                    <tr><th>Title</th><th>Assignee</th><th>Status</th><th>Due</th></tr>
                  </thead>
                  <tbody>
                    {tasks.map((t) => (
                      <tr key={t.id}>
                        <td><Link to={`/tasks/${t.id}`} className="fw-semibold text-decoration-none">{t.title}</Link></td>
                        <td className="small">{t.assigneeName || 'Unassigned'}</td>
                        <td><TaskStatusBadge status={t.status} /></td>
                        <td className={`small ${t.overdue ? 'text-danger fw-bold' : 'text-muted'}`}>{formatDate(t.dueDate)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>

        <div className="col-lg-5">
          <div className="pm-card p-3 h-100">
            <h6 className="fw-bold mb-3">Activity History</h6>
            {activity.length === 0 ? (
              <p className="text-muted small mb-0">No activity recorded yet.</p>
            ) : (
              <div className="list-group list-group-flush">
                {activity.map((a) => (
                  <div key={a.id} className="list-group-item px-0 py-2">
                    <div className="small fw-semibold">{a.details}</div>
                    <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                      {a.action} &bull; {formatDateTime(a.createdAt)}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
