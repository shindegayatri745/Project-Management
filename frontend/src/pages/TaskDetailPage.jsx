import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { extractErrorMessage } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner, PriorityBadge, TaskStatusBadge } from '../components/StatusBadge';
import { formatBytes, formatDate, formatDateTime } from '../utils/formatters';

export default function TaskDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const canManage = user.role === 'ADMIN' || user.role === 'PROJECT_MANAGER';

  const [task, setTask] = useState(null);
  const [projectTasks, setProjectTasks] = useState([]);
  const [comments, setComments] = useState([]);
  const [attachments, setAttachments] = useState([]);
  const [commentText, setCommentText] = useState('');
  const [prereqId, setPrereqId] = useState('');
  const [uploading, setUploading] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadTaskData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [taskRes, commRes, attRes] = await Promise.all([
        api.get(`/tasks/${id}`),
        api.get(`/tasks/${id}/comments`),
        api.get(`/tasks/${id}/attachments`),
      ]);
      setTask(taskRes.data);
      setComments(commRes.data || []);
      setAttachments(attRes.data || []);

      if (canManage) {
        const ptRes = await api.get(`/tasks?projectId=${taskRes.data.projectId}&size=100`);
        setProjectTasks(ptRes.data.content || []);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load task details'));
    } finally {
      setLoading(false);
    }
  }, [id, canManage]);

  useEffect(() => {
    loadTaskData();
  }, [loadTaskData]);

  const handleStatusChange = async (newStatus) => {
    setError('');
    try {
      await api.patch(`/tasks/${id}/status`, { status: newStatus });
      loadTaskData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update status'));
    }
  };

  const handleAddDependency = async (e) => {
    e.preventDefault();
    if (!prereqId) return;
    setError('');
    try {
      await api.post(`/tasks/${id}/dependencies`, { dependsOnTaskId: Number(prereqId) });
      setPrereqId('');
      loadTaskData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to add dependency'));
    }
  };

  const handleRemoveDependency = async (dependsOnTaskId) => {
    setError('');
    try {
      await api.delete(`/tasks/${id}/dependencies/${dependsOnTaskId}`);
      loadTaskData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to remove dependency'));
    }
  };

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    setError('');
    try {
      await api.post(`/tasks/${id}/comments`, { content: commentText });
      setCommentText('');
      loadTaskData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to add comment'));
    }
  };

  const handleUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    setError('');
    const formData = new FormData();
    formData.append('file', file);
    try {
      await api.post(`/tasks/${id}/attachments`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      loadTaskData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to upload file'));
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const handleDownload = async (attachment) => {
    try {
      const res = await api.get(`/attachments/${attachment.id}/download`, { responseType: 'blob' });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', attachment.originalFileName);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to download attachment'));
    }
  };

  if (loading) return <LoadingSpinner />;
  if (!task) return <div className="alert alert-danger">{error || 'Task not found'}</div>;

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
        <div>
          <Link to="/tasks" className="small text-decoration-none">&larr; Back to Tasks</Link>
          <h4 className="fw-bold mt-1 mb-0">{task.title}</h4>
          <div className="small text-muted">Project: {task.projectName}</div>
        </div>
        <div className="d-flex gap-2 align-items-center">
          <PriorityBadge priority={task.priority} />
          <TaskStatusBadge status={task.status} />
          <select
            className="form-select form-select-sm"
            style={{ width: 155 }}
            value={task.status}
            onChange={(e) => handleStatusChange(e.target.value)}
          >
            <option value="TO_DO">TO_DO</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="IN_REVIEW">IN_REVIEW</option>
            {canManage && <option value="COMPLETED">COMPLETED</option>}
          </select>
        </div>
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="row g-3 mb-4">
        <div className="col-lg-7">
          <div className="pm-card p-3 mb-3">
            <h6 className="fw-bold">Description</h6>
            <p className="text-muted small mb-3">{task.description || 'No description provided.'}</p>
            <div className="row g-2 small">
              <div className="col-sm-4"><strong>Assignee:</strong> {task.assigneeName || 'Unassigned'}</div>
              <div className="col-sm-4"><strong>Due Date:</strong> {formatDate(task.dueDate)}</div>
              <div className="col-sm-4"><strong>Est. Hours:</strong> {task.estimatedHours ?? '—'}</div>
            </div>
          </div>

          <div className="pm-card p-3">
            <h6 className="fw-bold mb-3">Comments ({comments.length})</h6>
            <form className="mb-3" onSubmit={handleAddComment}>
              <div className="input-group input-group-sm">
                <input
                  className="form-control"
                  placeholder="Write a comment..."
                  value={commentText}
                  onChange={(e) => setCommentText(e.target.value)}
                />
                <button className="btn btn-primary" type="submit">Post</button>
              </div>
            </form>
            {comments.length === 0 ? (
              <p className="text-muted small mb-0">No comments yet.</p>
            ) : (
              <div className="list-group list-group-flush">
                {comments.map((c) => (
                  <div key={c.id} className="list-group-item px-0 py-2">
                    <div className="d-flex justify-content-between small">
                      <span className="fw-semibold">{c.authorName}</span>
                      <span className="text-muted">{formatDateTime(c.createdAt)}</span>
                    </div>
                    <div className="small mt-1">{c.content}</div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        <div className="col-lg-5">
          <div className="pm-card p-3 mb-3">
            <h6 className="fw-bold mb-2">Prerequisite Dependencies</h6>
            {canManage && (
              <form className="d-flex gap-1 mb-3" onSubmit={handleAddDependency}>
                <select
                  className="form-select form-select-sm"
                  value={prereqId}
                  onChange={(e) => setPrereqId(e.target.value)}
                >
                  <option value="">Select prerequisite task...</option>
                  {projectTasks
                    .filter((pt) => pt.id !== task.id && !task.prerequisites?.some((p) => p.dependsOnTaskId === pt.id))
                    .map((pt) => (
                      <option key={pt.id} value={pt.id}>#{pt.id} - {pt.title}</option>
                    ))}
                </select>
                <button className="btn btn-primary btn-sm" type="submit">Add</button>
              </form>
            )}
            {!task.prerequisites || task.prerequisites.length === 0 ? (
              <p className="text-muted small mb-0">No prerequisite tasks.</p>
            ) : (
              <ul className="list-group list-group-flush">
                {task.prerequisites.map((dep) => (
                  <li key={dep.id} className="list-group-item px-0 py-2 d-flex justify-content-between align-items-center">
                    <div>
                      <Link to={`/tasks/${dep.dependsOnTaskId}`} className="small fw-semibold text-decoration-none">
                        #{dep.dependsOnTaskId} {dep.dependsOnTaskTitle}
                      </Link>
                      <div><TaskStatusBadge status={dep.dependsOnTaskStatus} /></div>
                    </div>
                    {canManage && (
                      <button
                        className="btn btn-outline-danger btn-sm py-0 px-2"
                        onClick={() => handleRemoveDependency(dep.dependsOnTaskId)}
                      >
                        &times;
                      </button>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </div>

          <div className="pm-card p-3">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <h6 className="fw-bold mb-0">Attachments ({attachments.length})</h6>
              <label className="btn btn-outline-primary btn-sm mb-0">
                {uploading ? 'Uploading...' : 'Upload File'}
                <input type="file" hidden disabled={uploading} onChange={handleUpload} />
              </label>
            </div>
            {attachments.length === 0 ? (
              <p className="text-muted small mb-0">No files attached yet.</p>
            ) : (
              <ul className="list-group list-group-flush">
                {attachments.map((att) => (
                  <li key={att.id} className="list-group-item px-0 py-2 d-flex justify-content-between align-items-center">
                    <div className="text-truncate me-2">
                      <div className="small fw-semibold text-truncate">{att.originalFileName}</div>
                      <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                        {formatBytes(att.fileSize)} &bull; {att.uploadedByName}
                      </div>
                    </div>
                    <button
                      className="btn btn-light btn-sm"
                      onClick={() => handleDownload(att)}
                    >
                      <i className="bi bi-download"></i>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
