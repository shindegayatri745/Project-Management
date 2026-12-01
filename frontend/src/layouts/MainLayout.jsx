import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useNotifications } from '../context/NotificationContext';

export default function MainLayout() {
  const { user, logout } = useAuth();
  const { unreadCount } = useNotifications();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const navItems = [
    { to: '/dashboard', label: 'Dashboard', icon: 'bi-speedometer2', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'] },
    { to: '/projects', label: 'Projects', icon: 'bi-folder2-open', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'] },
    { to: '/tasks', label: 'Tasks', icon: 'bi-list-check', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'] },
    { to: '/kanban', label: 'Kanban Board', icon: 'bi-kanban', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'] },
    { to: '/time-tracking', label: 'Time Tracking', icon: 'bi-clock-history', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'] },
    { to: '/notifications', label: 'Notifications', icon: 'bi-bell', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'], badge: unreadCount },
    { to: '/users', label: 'Team & Users', icon: 'bi-people', roles: ['ADMIN'] },
    { to: '/profile', label: 'Profile', icon: 'bi-person-circle', roles: ['ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE'] },
  ];

  return (
    <div className="d-flex">
      <aside className={`pm-sidebar p-3 d-flex flex-column ${sidebarOpen ? 'show' : ''}`}>
        <div className="d-flex align-items-center justify-content-between mb-4 px-2">
          <div className="d-flex align-items-center gap-2 text-white fw-bold fs-5">
            <i className="bi bi-layers-fill text-primary"></i>
            <span>SyncWork</span>
          </div>
          <button
            className="btn btn-sm btn-outline-light d-lg-none"
            onClick={() => setSidebarOpen(false)}
          >
            <i className="bi bi-x"></i>
          </button>
        </div>

        <nav className="nav flex-column flex-grow-1">
          {navItems
            .filter((item) => item.roles.includes(user?.role))
            .map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className="nav-link"
                onClick={() => setSidebarOpen(false)}
              >
                <i className={`bi ${item.icon}`}></i>
                <span className="flex-grow-1">{item.label}</span>
                {item.badge > 0 && (
                  <span className="badge rounded-pill text-bg-danger">{item.badge}</span>
                )}
              </NavLink>
            ))}
        </nav>

        <div className="border-top border-secondary pt-3 mt-3 px-2">
          <div className="small text-white fw-semibold text-truncate">{user?.fullName}</div>
          <div className="small text-secondary mb-2">{user?.role?.replace('_', ' ')}</div>
          <button className="btn btn-outline-light btn-sm w-100" onClick={handleLogout}>
            <i className="bi bi-box-arrow-right me-1"></i> Sign Out
          </button>
        </div>
      </aside>

      <div className="pm-main flex-grow-1">
        <header className="bg-white border-bottom px-4 py-2 d-flex align-items-center justify-content-between sticky-top">
          <div className="d-flex align-items-center gap-2">
            <button
              className="btn btn-outline-secondary btn-sm d-lg-none"
              onClick={() => setSidebarOpen(true)}
            >
              <i className="bi bi-list"></i>
            </button>
            <span className="text-muted small d-none d-sm-inline">
              Enterprise Project Management &amp; Collaboration
            </span>
          </div>

          <div className="d-flex align-items-center gap-3">
            <NavLink to="/notifications" className="btn btn-light btn-sm position-relative">
              <i className="bi bi-bell"></i>
              {unreadCount > 0 && (
                <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
                  {unreadCount}
                </span>
              )}
            </NavLink>
            <span className="badge text-bg-primary">{user?.role?.replace('_', ' ')}</span>
          </div>
        </header>

        <main className="p-4 flex-grow-1">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
