import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/api';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login(email, password);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid email or password'));
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail, demoPass) => {
    setEmail(demoEmail);
    setPassword(demoPass);
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center bg-light p-3">
      <div className="pm-card p-4 p-md-5" style={{ maxWidth: 440, width: '100%' }}>
        <div className="text-center mb-4">
          <div className="fs-3 fw-bold text-primary mb-1">
            <i className="bi bi-layers-fill me-2"></i>SyncWork
          </div>
          <p className="text-muted small mb-0">Sign in to your project workspace</p>
        </div>

        {error && <div className="alert alert-danger py-2 small">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <label className="form-label small fw-semibold">Email Address</label>
            <input
              type="email"
              className="form-control"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@company.com"
            />
          </div>
          <div className="mb-3">
            <label className="form-label small fw-semibold">Password</label>
            <input
              type="password"
              className="form-control"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
            />
          </div>
          <button type="submit" className="btn btn-primary w-100 mb-3" disabled={submitting}>
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="border-top pt-3 mt-2">
          <div className="small text-muted mb-2 text-center">Seeded Demo Accounts:</div>
          <div className="d-flex gap-2 justify-content-center flex-wrap">
            <button
              type="button"
              className="btn btn-outline-secondary btn-sm"
              onClick={() => fillDemo('admin@pm.local', 'Admin@123')}
            >
              Admin
            </button>
            <button
              type="button"
              className="btn btn-outline-secondary btn-sm"
              onClick={() => fillDemo('pm@pm.local', 'Manager@123')}
            >
              Project Manager
            </button>
            <button
              type="button"
              className="btn btn-outline-secondary btn-sm"
              onClick={() => fillDemo('employee@pm.local', 'Employee@123')}
            >
              Employee
            </button>
          </div>
        </div>

        <div className="text-center mt-3 small">
          New employee? <Link to="/register">Create an account</Link>
        </div>
      </div>
    </div>
  );
}
