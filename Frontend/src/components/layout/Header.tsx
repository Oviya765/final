import { useState, useRef, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Menu, Search, Bell, Sun, Moon, Users, Stethoscope, Pill, FlaskConical } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { useTheme } from '../../contexts/ThemeContext';
import { globalSearch } from '../../services/searchService';
import type { SearchResult } from '../../services/searchService';
import type { UserRole } from '../../models/types';
import { 
  getUserNotifications, 
  getUnreadCount, 
  markAsRead, 
  markAllAsRead, 
  type NotificationDto 
} from '../../services/notificationService';
import { toast } from 'react-hot-toast';
import './Header.css';

interface HeaderProps {
  onMenuClick: () => void;
  title: string;
  subtitle?: string;
}

const TYPE_META: Record<string, { icon: React.ElementType; color: string; label: string }> = {
  patient: { icon: Users, color: '#2563eb', label: 'Patient' },
  encounter: { icon: Stethoscope, color: '#7c3aed', label: 'Encounter' },
  prescription: { icon: Pill, color: '#059669', label: 'Prescription' },
  lab: { icon: FlaskConical, color: '#d97706', label: 'Lab Order' },
};

export default function Header({ onMenuClick, title, subtitle }: HeaderProps) {
  const { user } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const [query, setQuery] = useState('');
  const [results, setResults] = useState<SearchResult[]>([]);
  const [showDropdown, setShowDropdown] = useState(false);
  const [searching, setSearching] = useState(false);
  const [activeIdx, setActiveIdx] = useState(-1);
  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  // Notifications State
  const [notifications, setNotifications] = useState<NotificationDto[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [showNotifications, setShowNotifications] = useState(false);
  const notifRef = useRef<HTMLDivElement>(null);

  const fetchNotifications = useCallback(async () => {
    if (!user) return;
    try {
      const [list, count] = await Promise.all([
        getUserNotifications(),
        getUnreadCount()
      ]);
      setNotifications(list);
      setUnreadCount(count);
    } catch (err) {
      console.warn('Failed to load notifications', err);
    }
  }, [user]);

  useEffect(() => {
    fetchNotifications();
    const interval = setInterval(fetchNotifications, 30000);
    return () => clearInterval(interval);
  }, [fetchNotifications]);

  const doSearch = useCallback(async (q: string) => {
    if (q.trim().length < 2) { setResults([]); setShowDropdown(false); return; }
    setSearching(true);
    try {
      const res = await globalSearch(q, (user?.role || 'PATIENT') as UserRole);
      setResults(res);
      setShowDropdown(res.length > 0);
      setActiveIdx(-1);
    } catch { setResults([]); }
    finally { setSearching(false); }
  }, [user?.role]);

  const handleChange = (val: string) => {
    setQuery(val);
    if (debounceRef.current) clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => doSearch(val), 300);
  };

  const handleSelect = (result: SearchResult) => {
    setShowDropdown(false);
    setQuery('');
    setResults([]);
    navigate(result.path);
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (!showDropdown) return;
    if (e.key === 'ArrowDown') { e.preventDefault(); setActiveIdx(i => Math.min(i + 1, results.length - 1)); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); setActiveIdx(i => Math.max(i - 1, 0)); }
    else if (e.key === 'Enter' && activeIdx >= 0) { e.preventDefault(); handleSelect(results[activeIdx]); }
    else if (e.key === 'Escape') { setShowDropdown(false); }
  };

  // Close dropdown on outside click
  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setShowDropdown(false);
      }
      if (notifRef.current && !notifRef.current.contains(e.target as Node)) {
        setShowNotifications(false);
      }
    };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, []);

  const handleNotificationClick = async (n: NotificationDto) => {
    setShowNotifications(false);
    if (n.status === 'UNREAD') {
      try {
        await markAsRead(n.notificationId);
        fetchNotifications();
      } catch (err) {
        console.warn('Failed to mark notification as read', err);
      }
    }
    // Navigate based on category
    switch (n.category) {
      case 'APPOINTMENT': navigate('/appointments'); break;
      case 'PRESCRIPTION': navigate('/prescriptions'); break;
      case 'LAB_RESULT': navigate('/lab'); break;
      case 'BILLING': navigate('/invoices'); break;
      default: navigate('/dashboard'); break;
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllAsRead();
      toast.success('All notifications marked as read');
      fetchNotifications();
    } catch (err: any) {
      toast.error('Failed to clear notifications');
    }
  };

  const getNotifIcon = (category: string) => {
    switch (category) {
      case 'APPOINTMENT': return <Users size={16} />;
      case 'PRESCRIPTION': return <Pill size={16} />;
      case 'LAB_RESULT': return <FlaskConical size={16} />;
      default: return <Bell size={16} />;
    }
  };

  const formatTimeAgo = (dateStr: string) => {
    const d = new Date(dateStr);
    const now = new Date();
    const diffMs = now.getTime() - d.getTime();
    const diffMins = Math.floor(diffMs / 60000);
    const diffHours = Math.floor(diffMins / 60);
    const diffDays = Math.floor(diffHours / 24);
    
    if (diffMins < 1) return 'Just now';
    if (diffMins < 60) return `${diffMins}m ago`;
    if (diffHours < 24) return `${diffHours}h ago`;
    return `${diffDays}d ago`;
  };

  return (
    <header className="header">
      <style>{`
        .notification-item-hover:hover {
          background: rgba(6, 182, 212, 0.05) !important;
        }
        .notifications-dropdown::-webkit-scrollbar {
          width: 6px;
        }
        .notifications-dropdown::-webkit-scrollbar-thumb {
          background: rgba(255, 255, 255, 0.1);
          border-radius: 3px;
        }
      `}</style>

      <div className="header-left">
        <button className="header-hamburger" onClick={onMenuClick} aria-label="Toggle menu">
          <Menu size={22} />
        </button>
        <div className="header-title">
          <h1>{title}</h1>
          {subtitle && <p>{subtitle}</p>}
        </div>
      </div>
      <div className="header-right">
        <div className="header-search" ref={containerRef}>
          <Search className="search-icon" size={16} />
          <input
            type="text"
            placeholder="Search patients, encounters..."
            aria-label="Global search"
            value={query}
            onChange={e => handleChange(e.target.value)}
            onFocus={() => { if (results.length > 0) setShowDropdown(true); }}
            onKeyDown={handleKeyDown}
          />
          {showDropdown && (
            <div className="search-dropdown">
              {searching && <div className="search-dropdown-loading">Searching...</div>}
              {results.map((r, idx) => {
                const meta = TYPE_META[r.type];
                const Icon = meta.icon;
                return (
                  <div
                    key={`${r.type}-${r.id}`}
                    className={`search-dropdown-item ${idx === activeIdx ? 'active' : ''}`}
                    onMouseDown={() => handleSelect(r)}
                    onMouseEnter={() => setActiveIdx(idx)}
                  >
                    <div className="search-item-icon" style={{ background: meta.color + '18', color: meta.color }}>
                      <Icon size={14} />
                    </div>
                    <div className="search-item-content">
                      <div className="search-item-title">{r.title}</div>
                      <div className="search-item-sub">{r.subtitle}</div>
                    </div>
                    <span className="search-item-badge" style={{ color: meta.color }}>{meta.label}</span>
                  </div>
                );
              })}
              {!searching && results.length === 0 && query.trim().length >= 2 && (
                <div className="search-dropdown-empty">No results found</div>
              )}
            </div>
          )}
        </div>
        
        <button
          className="btn btn-ghost btn-icon"
          onClick={toggleTheme}
          title={theme === 'light' ? 'Switch to Dark Mode' : 'Switch to Light Mode'}
          style={{ transition: 'transform 0.2s ease-out' }}
        >
          {theme === 'light' ? <Moon size={20} /> : <Sun size={20} />}
        </button>

        {/* Notifications Icon and Dropdown */}
        <div className="header-notifications-container" ref={notifRef} style={{ position: 'relative' }}>
          <button 
            className="btn btn-ghost btn-icon" 
            title="Notifications"
            onClick={() => setShowNotifications(prev => !prev)}
            style={{ position: 'relative' }}
          >
            <Bell size={20} />
            {unreadCount > 0 && (
              <span style={{
                position: 'absolute',
                top: '4px',
                right: '4px',
                width: '8px',
                height: '8px',
                borderRadius: '50%',
                background: '#ef4444',
                boxShadow: '0 0 0 2px var(--color-surface)'
              }}></span>
            )}
          </button>
          
          {showNotifications && (
            <div className="notifications-dropdown" style={{
              position: 'absolute',
              top: '100%',
              right: 0,
              width: '320px',
              maxHeight: '400px',
              background: 'var(--color-surface)',
              border: '1px solid var(--color-border)',
              borderRadius: '12px',
              boxShadow: 'var(--shadow-lg)',
              marginTop: '8px',
              zIndex: 1000,
              display: 'flex',
              flexDirection: 'column',
              overflow: 'hidden'
            }}>
              <div style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                padding: '12px 16px',
                borderBottom: '1px solid var(--color-border)'
              }}>
                <span style={{ fontWeight: 600, fontSize: '0.9rem' }}>Notifications ({unreadCount})</span>
                {unreadCount > 0 && (
                  <button 
                    onClick={handleMarkAllRead} 
                    style={{
                      background: 'none',
                      border: 'none',
                      color: 'var(--color-primary)',
                      fontSize: '0.75rem',
                      fontWeight: 600,
                      cursor: 'pointer',
                      padding: 0
                    }}
                  >
                    Mark all read
                  </button>
                )}
              </div>
              <div style={{ overflowY: 'auto', flex: 1, maxHeight: '320px' }}>
                {notifications.length === 0 ? (
                  <div style={{
                    padding: '24px',
                    textAlign: 'center',
                    color: 'var(--color-text-muted)',
                    fontSize: '0.8rem'
                  }}>
                    No notifications
                  </div>
                ) : (
                  notifications.map((n) => (
                    <div 
                      key={n.notificationId}
                      onClick={() => handleNotificationClick(n)}
                      style={{
                        padding: '12px 16px',
                        borderBottom: '1px solid var(--color-border-light)',
                        cursor: 'pointer',
                        background: n.status === 'UNREAD' ? 'rgba(6, 182, 212, 0.03)' : 'transparent',
                        transition: 'background 0.2s ease',
                        display: 'flex',
                        gap: '12px',
                        alignItems: 'flex-start'
                      }}
                      className="notification-item-hover"
                    >
                      <div style={{
                        marginTop: '2px',
                        color: n.severity === 'CRITICAL' ? '#ef4444' : 'var(--color-primary)'
                      }}>
                        {getNotifIcon(n.category)}
                      </div>
                      <div style={{ flex: 1 }}>
                        <div style={{
                          fontSize: '0.8rem',
                          fontWeight: n.status === 'UNREAD' ? 600 : 500,
                          color: 'var(--color-text)',
                          lineHeight: '1.4'
                        }}>
                          {n.message}
                        </div>
                        <span style={{
                          fontSize: '0.7rem',
                          color: 'var(--color-text-muted)',
                          display: 'block',
                          marginTop: '4px'
                        }}>
                          {formatTimeAgo(n.createdAt)}
                        </span>
                      </div>
                      {n.status === 'UNREAD' && (
                        <div style={{
                          width: '6px',
                          height: '6px',
                          borderRadius: '50%',
                          background: 'var(--color-primary)',
                          marginTop: '6px'
                        }}></div>
                      )}
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </div>

        <div className="sidebar-user-avatar" style={{ width: 32, height: 32, fontSize: '0.75rem' }}>
          {user?.name ? user.name.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase() : '??'}
        </div>
      </div>
    </header>
  );
}
