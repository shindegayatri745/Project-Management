import React from 'react';
import { useNotifications } from '../context/NotificationContext';
import { formatDateTime } from '../utils/formatters';

export default function NotificationsPage() {
  const { notifications, unreadCount, markAsRead, markAllAsRead } = useNotifications();

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-4">
        <div>
          <h4 className="fw-bold mb-0">Notifications</h4>
          <p className="text-muted small mb-0">{unreadCount} unread notification(s)</p>
        </div>
        {unreadCount > 0 && (
          <button className="btn btn-outline-primary btn-sm" onClick={markAllAsRead}>
            Mark All as Read
          </button>
        )}
      </div>

      <div className="pm-card p-3">
        {notifications.length === 0 ? (
          <div className="text-center text-muted py-4">You have no notifications yet.</div>
        ) : (
          <div className="list-group list-group-flush">
            {notifications.map((n) => (
              <div
                key={n.id}
                className={`list-group-item px-2 py-3 d-flex justify-content-between align-items-center ${
                  !n.read ? 'bg-light' : ''
                }`}
              >
                <div>
                  <div className="small fw-semibold">
                    {!n.read && <span className="badge text-bg-primary me-2">New</span>}
                    {n.message}
                  </div>
                  <div className="text-muted" style={{ fontSize: '0.78rem' }}>
                    {n.type} &bull; {formatDateTime(n.createdAt)}
                  </div>
                </div>
                {!n.read && (
                  <button className="btn btn-sm btn-outline-secondary" onClick={() => markAsRead(n.id)}>
                    Mark Read
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
