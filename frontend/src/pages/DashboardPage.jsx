import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { extractErrorMessage } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner, ProjectStatusBadge, TaskStatusBadge } from '../components/StatusBadge';
import { formatDate, formatDateTime } from '../utils/formatters';

function StatCard({ label, value, icon, color = 'primary' }) {
  return (
    <div className="col-sm-6 col-xl-3">
      <div className="pm-card pm-stat-card p-3 h-100">
        <div className="d-flex justify-content-between align-items-center">
          <div>
            <div className="text-muted small fw-semibold">{label}</div>
            <div className="fs-3 fw-bold mt-1">{value}</div>
          </div>
          <div className={`fs-2 text-${color} opacity-75`}>
            <i className={`bi ${icon}`}></i>
          </div>
        </div>
      </div>
    </div>
  );
}

function DistributionChart({ distribution = {}, total = 0 }) {
  const items = [
    { key: 'TO_DO', label: 'To Do', color: 'secondary' },
    { key: 'IN_PROGRESS', label: 'In Progress', color: 'primary' },
    { key: 'IN_REVIEW', label: 'In Review', color: 'warning' },
    { key: 'COMPLETED', label: 'Completed', color: 'success' },
  ];
  return (
    <div className="pm-card p-3 h-100">
      <h6 className="fw-bold mb-3">Task Status Distribution</h6>
      {items.map((item) => {
        const count = distribution[item.key] || 0;
        const pct = total > 0 ? Math.round((count / total) * 100) : 0;
        return (
          <div key={item.key} className="mb-3">
            <div className="d-flex justify-content-between small mb-1">
              <span>{item.label}</span>
              <span className="fw-semibold">{count} ({pct}%)</span>
            </div>
            <div className="progress" style={{ height: 8 }}>
              <div className={`progress-bar bg-${item.color}`} style={{ width: `${pct}%` }} />
            </div>
          </div>
        );
      })}
    </div>
  );
}

export default function DashboardPage() {
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [analytics, setAnalytics] = useState(null);
  const [projects, setProjects] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [activity, setActivity] = useState([]);

  useEffect(() => {
    const loadDashboard = async () => {
      setLoading(true);
      setError('');
      try {
        if (user.role === 'ADMIN') {
          const [anRes, projRes, actRes] = await Promise.all([
            api.get('/analytics/admin'),
            api.get('/projects?size=5'),
            api.get('/activity?size=8'),
          ]);
          setAnalytics(anRes.data);
          setProjects(projRes.data.content || []);
          setActivity(actRes.data.content || []);
        } else if (user.role === 'PROJECT_MANAGER') {
          const [projRes, taskRes] = await Promise.all([
            api.get('/projects?size=10'),
            api.get('/tasks?size=10'),
          ]);
          const projList = projRes.data.content || [];
          setProjects(projList);
          setTasks(taskRes.data.content || []);
          if (projList.length > 0) {
            const firstProjAn = await api.get(`/analytics/projects/${projList[0].id}`);
            setAnalytics(firstProjAn.data);
          }
        } else {
          const [anRes, projRes, taskRes] = await Promise.all([
            api.get('/analytics/employee'),
            api.get('/projects?size=5'),
            api.get(`/tasks?assigneeId=${user.id}&size=8`),
          ]);
          setAnalytics(anRes.data);
          setProjects(projRes.data.content || []);
          setTasks(taskRes.data.content || []);
        }
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load dashboard'));
      } finally {
        setLoading(false);
      }
    };
    loadDashboard();
  }, [user]);

  if (loading) return <LoadingSpinner message="Loading dashboard..." />;

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-4 flex-wrap gap-2">
        <div>
          <h4 className="fw-bold mb-1">Welcome back, {user.fullName}</h4>
          <p className="text-muted small mb-0">
            {user.role === 'ADMIN' && 'Organization-wide overview and employee management'}
            {user.role === 'PROJECT_MANAGER' && 'Manage your projects, team workload, and delivery'}
            {user.role === 'EMPLOYEE' && 'Your assigned tasks, deadlines, and logged hours'}
          </p>
        </div>
        <div className="d-flex gap-2">
          {user.role === 'ADMIN' && (
            <Link to="/users" className="btn btn-outline-primary btn-sm">
              <i className="bi bi-people me-1"></i> Manage Users
            </Link>
          )}
          <Link to="/kanban" className="btn btn-primary btn-sm">
            <i className="bi bi-kanban me-1"></i> Open Kanban Board
          </Link>
        </div>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      {user.role === 'ADMIN' && analytics && (
        <>
          <div className="row g-3 mb-4">
            <StatCard label="Total Employees" value={`${analytics.activeEmployees}/${analytics.totalEmployees}`} icon="bi-people" />
            <StatCard label="Active Projects" value={`${analytics.activeProjects}/${analytics.totalProjects}`} icon="bi-folder-check" color="success" />
            <StatCard label="Overdue Tasks" value={analytics.overdueTasks} icon="bi-exclamation-triangle" color="danger" />
            <StatCard label="Total Logged Hours" value={`${analytics.totalLoggedHours}h`} icon="bi-clock" color="info" />
          </div>
          <div className="row g-3">
            <div className="col-lg-5">
              <DistributionChart distribution={analytics.taskDistribution} total={analytics.totalTasks} />
            </div>
            <div className="col-lg-7">
              <div className="pm-card p-3 h-100">
                <h6 className="fw-bold mb-3">Recent System Activity</h6>
                {activity.length === 0 ? (
                  <p className="text-muted small mb-0">No activity recorded yet.</p>
                ) : (
                  <div className="list-group list-group-flush">
                    {activity.map((item) => (
                      <div key={item.id} className="list-group-item px-0 py-2">
                        <div className="small fw-semibold">{item.details}</div>
                        <div className="text-muted" style={{ fontSize: '0.78rem' }}>
                          {item.action} &bull; {formatDateTime(item.createdAt)}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}

      {user.role === 'PROJECT_MANAGER' && (
        <>
          <div className="row g-3 mb-4">
            <StatCard label="Projects Managed" value={projects.length} icon="bi-folder2-open" />
            <StatCard label="Total Tasks (Lead Project)" value={analytics?.totalTasks ?? 0} icon="bi-list-task" color="info" />
            <StatCard label="Overdue Tasks" value={analytics?.overdueTasks ?? 0} icon="bi-exclamation-circle" color="danger" />
            <StatCard label="Logged Hours" value={`${analytics?.totalLoggedHours ?? 0}h`} icon="bi-clock-history" color="success" />
          </div>
          <div className="row g-3">
            <div className="col-lg-5">
              <DistributionChart distribution={analytics?.taskDistribution} total={analytics?.totalTasks ?? 0} />
            </div>
            <div className="col-lg-7">
              <div className="pm-card p-3 h-100">
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <h6 className="fw-bold mb-0">Managed Projects</h6>
                  <Link to="/projects" className="small text-decoration-none">View All</Link>
                </div>
                {projects.length === 0 ? (
                  <p className="text-muted small mb-0">No projects yet. Create one to get started.</p>
                ) : (
                  <div className="table-responsive">
                    <table className="table table-sm align-middle mb-0">
                      <thead>
                        <tr><th>Project</th><th>Status</th><th>Progress</th></tr>
                      </thead>
                      <tbody>
                        {projects.map((p) => (
                          <tr key={p.id}>
                            <td><Link to={`/projects/${p.id}`} className="fw-semibold text-decoration-none">{p.name}</Link></td>
                            <td><ProjectStatusBadge status={p.status} /></td>
                            <td style={{ minWidth: 120 }}>
                              <div className="progress" style={{ height: 8 }}>
                                <div className="progress-bar bg-success" style={{ width: `${p.progressPercentage}%` }} />
                              </div>
                              <small className="text-muted">{p.progressPercentage}%</small>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}

      {user.role === 'EMPLOYEE' && analytics && (
        <>
          <div className="row g-3 mb-4">
            <StatCard label="Assigned Tasks" value={analytics.totalAssignedTasks} icon="bi-list-check" />
            <StatCard label="In Progress" value={analytics.inProgressTasks} icon="bi-play-circle" color="info" />
            <StatCard label="Overdue Tasks" value={analytics.overdueTasks} icon="bi-exclamation-triangle" color="danger" />
            <StatCard label="My Logged Hours" value={`${analytics.totalLoggedHours}h`} icon="bi-clock" color="success" />
          </div>
          <div className="row g-3">
            <div className="col-lg-5">
              <DistributionChart distribution={analytics.taskDistribution} total={analytics.totalAssignedTasks} />
            </div>
            <div className="col-lg-7">
              <div className="pm-card p-3 h-100">
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <h6 className="fw-bold mb-0">My Assigned Tasks</h6>
                  <Link to="/tasks" className="small text-decoration-none">View All</Link>
                </div>
                {tasks.length === 0 ? (
                  <p className="text-muted small mb-0">No tasks assigned to you yet.</p>
                ) : (
                  <div className="table-responsive">
                    <table className="table table-sm align-middle mb-0">
                      <thead>
                        <tr><th>Task</th><th>Project</th><th>Status</th><th>Due Date</th></tr>
                      </thead>
                      <tbody>
                        {tasks.map((t) => (
                          <tr key={t.id}>
                            <td><Link to={`/tasks/${t.id}`} className="fw-semibold text-decoration-none">{t.title}</Link></td>
                            <td className="small text-muted">{t.projectName}</td>
                            <td><TaskStatusBadge status={t.status} /></td>
                            <td className={`small ${t.overdue ? 'text-danger fw-bold' : 'text-muted'}`}>
                              {formatDate(t.dueDate)}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
