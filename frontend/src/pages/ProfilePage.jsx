import React from 'react';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user } = useAuth();

  return (
    <div>
      <h4 className="fw-bold mb-4">Profile &amp; Account Settings</h4>
      <div className="pm-card p-4" style={{ maxWidth: 600 }}>
        <div className="d-flex align-items-center gap-3 mb-4">
          <div
            className="rounded-circle bg-primary text-white d-flex align-items-center justify-content-center fw-bold fs-4"
            style={{ width: 56, height: 56 }}
          >
            {user?.fullName?.charAt(0)?.toUpperCase()}
          </div>
          <div>
            <h5 className="fw-bold mb-0">{user?.fullName}</h5>
            <span className="badge text-bg-primary">{user?.role}</span>
          </div>
        </div>

        <div className="row g-3 small">
          <div className="col-sm-6">
            <div className="text-muted">Email</div>
            <div className="fw-semibold">{user?.email}</div>
          </div>
          <div className="col-sm-6">
            <div className="text-muted">Account Status</div>
            <div className="fw-semibold">{user?.active ? 'Active' : 'Inactive'}</div>
          </div>
          <div className="col-sm-6">
            <div className="text-muted">Department</div>
            <div className="fw-semibold">{user?.department || '—'}</div>
          </div>
          <div className="col-sm-6">
            <div className="text-muted">Designation</div>
            <div className="fw-semibold">{user?.designation || '—'}</div>
          </div>
        </div>
      </div>
    </div>
  );
}
