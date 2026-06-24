import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { getAllOrders, getAllResults } from '../../services/labService';
import type { LabOrderResponseDto, LabResultResponseDto } from '../../models/types';
import { toast } from 'react-hot-toast';
import {
  FlaskConical,
  TestTube2,
  FileCheck,
  Clock,
  ClipboardList,
  Eye,
  AlertOctagon,
} from 'lucide-react';

export default function LabTechDashboard() {
  const navigate = useNavigate();

  const [labOrders, setLabOrders] = useState<LabOrderResponseDto[]>([]);
  const [labResults, setLabResults] = useState<LabResultResponseDto[]>([]);
  const [loading, setLoading] = useState(true);

  // Pagination & Filter States
  const [orderView, setOrderView] = useState<'PENDING' | 'COLLECTED' | 'COMPLETED'>('PENDING');
  const [currentPage, setCurrentPage] = useState(1);
  const itemsPerPage = 5;

  useEffect(() => {
    loadData();
  }, []);

  // Reset page when switching tabs
  useEffect(() => {
    setCurrentPage(1);
  }, [orderView]);

  const loadData = async () => {
    setLoading(true);
    try {
      const [orders, results] = await Promise.all([
        getAllOrders(),
        getAllResults(),
      ]);
      setLabOrders(orders);
      setLabResults(results);
    } catch (err: any) {
      console.error('Lab tech dashboard load error', err);
      toast.error('Failed to load dashboard data');
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return <div className="page-spinner"><div className="spinner"></div></div>;
  }

  // Helpers
  const isToday = (dateStr: string | null) => {
    if (!dateStr) return true; // Treat uncollected/pending as today's active tasks
    const d = new Date(dateStr);
    const today = new Date();
    return d.getDate() === today.getDate() &&
           d.getMonth() === today.getMonth() &&
           d.getFullYear() === today.getFullYear();
  };

  const getPatientNameForOrder = (orderId: number) => {
    const found = labOrders.find(o => o.labOrderId === orderId);
    return found ? found.patientName : 'Unknown Patient';
  };

  const getLabStatusBadge = (status: string) => {
    const map: Record<string, { cls: string; label: string }> = {
      'ORDERED': { cls: 'badge-warning', label: 'Ordered' },
      'COLLECTED': { cls: 'badge-info', label: 'Collected' },
      'RESULTS_REPORTED': { cls: 'badge-success', label: 'Reported' },
      'CRITICAL_REPORTED': { cls: 'badge-danger', label: 'Critical' },
      'CANCELLED': { cls: 'badge-neutral', label: 'Cancelled' },
    };
    const s = map[status] || { cls: 'badge-neutral', label: status };
    return <span className={`badge ${s.cls}`}><span className="badge-dot"></span>{s.label}</span>;
  };

  const parseTests = (testsJson: string): string => {
    try {
      const tests = JSON.parse(testsJson);
      if (Array.isArray(tests)) {
        return tests.map((t: any) => t.testName || t.name || t.code || t).join(', ');
      }
      return testsJson;
    } catch {
      return testsJson || '—';
    }
  };

  const formatDate = (dateStr: string) => {
    if (!dateStr) return '—';
    const d = new Date(dateStr);
    return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  };

  const formatTime = (dateStr: string) => {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' });
  };

  // KPIs
  const pendingOrders = labOrders.filter(o => o.status === 'ORDERED');
  const samplesCollected = labOrders.filter(o => o.status === 'COLLECTED');
  const completedReports = labResults.length;
  const criticalResults = labResults.filter(r => r.flag === 'CRITICAL');

  // Filter lists based on View
  const pendingOrdersList = labOrders.filter(o => o.status === 'ORDERED');
  const samplesCollectedList = labOrders.filter(o => o.status === 'COLLECTED');
  const completedReportsList = labOrders.filter(o => o.status === 'RESULTS_REPORTED' || o.status === 'CRITICAL_REPORTED');

  const activeOrdersList = 
    orderView === 'PENDING' ? pendingOrdersList :
    orderView === 'COLLECTED' ? samplesCollectedList :
    completedReportsList;

  // Pagination calculation
  const totalItems = activeOrdersList.length;
  const totalPages = Math.ceil(totalItems / itemsPerPage);
  const startIndex = (currentPage - 1) * itemsPerPage;
  const paginatedOrders = activeOrdersList.slice(startIndex, startIndex + itemsPerPage);

  const stats = [
    { label: 'Pending Lab Orders', value: pendingOrders.length.toString(), icon: <Clock size={22} />, color: 'warning' },
    { label: 'Samples Collected', value: samplesCollected.length.toString(), icon: <TestTube2 size={22} />, color: 'info' },
    { label: 'Completed Reports', value: completedReports.toString(), icon: <FileCheck size={22} />, color: 'success' },
    { label: 'Critical Alerts', value: criticalResults.length.toString(), icon: <AlertOctagon size={22} />, color: 'danger', iconBg: 'rgba(239, 68, 68, 0.08)', iconColor: '#ef4444' },
  ];

  return (
    <div>
      <style>{`
        .lab-layout-grid {
          display: grid;
          grid-template-columns: 7fr 3fr;
          gap: 24px;
          margin-top: 16px;
        }
        .critical-item {
          border-left: 3px solid #ef4444;
          background: rgba(239, 68, 68, 0.02);
          border-radius: 6px;
          padding: 12px;
          margin-bottom: 12px;
          border-top: 1px solid rgba(239, 68, 68, 0.06);
          border-right: 1px solid rgba(239, 68, 68, 0.06);
          border-bottom: 1px solid rgba(239, 68, 68, 0.06);
          transition: all 0.2s ease;
        }
        .critical-item:hover {
          background: rgba(239, 68, 68, 0.04);
          transform: translateX(2px);
        }
        @media (max-width: 1024px) {
          .lab-layout-grid {
            grid-template-columns: 1fr;
          }
        }
      `}</style>

      {/* Welcome */}
      <div style={{ marginBottom: '32px' }}>
        <h2 style={{ fontSize: '1.5rem', fontWeight: 700, letterSpacing: '-0.5px' }}>
          Lab Technician Dashboard 🔬
        </h2>
        <p style={{ color: 'var(--color-text-secondary)', marginTop: '4px' }}>
          Process lab orders, collect samples, and report results.
        </p>
      </div>

      {/* Stats Grid */}
      <div className="stats-grid" style={{ marginBottom: '32px' }}>
        {stats.map((stat) => (
          <div className="stat-card" key={stat.label}>
            <div 
              className={`stat-card-icon ${stat.color}`}
              style={stat.iconBg ? { background: stat.iconBg, color: stat.iconColor } : undefined}
            >
              {stat.icon}
            </div>
            <div className="stat-card-info">
              <h3 style={stat.color === 'danger' && criticalResults.length > 0 ? { color: '#ef4444' } : undefined}>
                {stat.value}
              </h3>
              <p>{stat.label}</p>
            </div>
          </div>
        ))}
      </div>

      {/* Quick Actions */}
      <div style={{ marginBottom: '32px' }}>
        <h3 style={{ fontSize: '1rem', fontWeight: 600, marginBottom: '16px' }}>Quick Actions</h3>
        <div className="quick-actions">
          <div className="quick-action-card" onClick={() => navigate('/lab')}>
            <div className="qa-icon" style={{ background: 'var(--color-primary-light)', color: 'var(--color-primary)' }}>
              <ClipboardList size={24} />
            </div>
            <h4>Record Results</h4>
            <p>Enter lab test results</p>
          </div>
          <div className="quick-action-card" onClick={() => navigate('/lab')}>
            <div className="qa-icon" style={{ background: 'rgba(59, 130, 246, 0.08)', color: 'var(--color-info)' }}>
              <Eye size={24} />
            </div>
            <h4>View Orders</h4>
            <p>See pending lab orders</p>
          </div>
        </div>
      </div>

      {/* Main Grid: Orders Table & Critical Reports */}
      <div className="lab-layout-grid">
        {/* Left Column: Lab Orders Table */}
        <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
          <div className="card-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px', borderBottom: '1px solid var(--color-border)', paddingBottom: '16px' }}>
            <h3 style={{ display: 'flex', alignItems: 'center', gap: '8px', margin: 0 }}>
              <FlaskConical size={18} style={{ color: 'var(--color-primary)' }} />
              Lab Orders
            </h3>
            {/* Toggle Chips */}
            <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
              <button
                type="button"
                className={`filter-chip ${orderView === 'PENDING' ? 'active' : ''}`}
                onClick={() => setOrderView('PENDING')}
              >
                Pending Orders
              </button>
              <button
                type="button"
                className={`filter-chip ${orderView === 'COLLECTED' ? 'active' : ''}`}
                onClick={() => setOrderView('COLLECTED')}
              >
                Samples Collected
              </button>
              <button
                type="button"
                className={`filter-chip ${orderView === 'COMPLETED' ? 'active' : ''}`}
                onClick={() => setOrderView('COMPLETED')}
              >
                Completed Reports
              </button>
            </div>
          </div>
          <div className="card-body" style={{ padding: '16px 0 0', flex: 1 }}>
            {activeOrdersList.length === 0 ? (
              <div className="empty-state" style={{ padding: '40px 0' }}>
                <p style={{ color: 'var(--color-text-secondary)', fontSize: '0.85rem' }}>
                  No lab orders found in this category.
                </p>
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
                <div className="data-table-wrapper" style={{ border: 'none', boxShadow: 'none', flex: 1 }}>
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Patient</th>
                        <th>Test</th>
                        <th>Status</th>
                        <th>Date</th>
                      </tr>
                    </thead>
                    <tbody>
                      {paginatedOrders.map((order, i) => {
                        const canNavigate = order.status === 'COLLECTED' || order.status === 'RESULTS_REPORTED' || order.status === 'CRITICAL_REPORTED';
                        return (
                          <tr 
                            key={i}
                            onClick={() => { if (canNavigate) navigate(`/lab/${order.labOrderId}`); }}
                            style={{ cursor: canNavigate ? 'pointer' : 'default' }}
                            className={order.status === 'CRITICAL_REPORTED' ? 'row-critical-highlight' : ''}
                          >
                            <td className="cell-main" style={{ fontWeight: 600 }}>{order.patientName}</td>
                            <td>{parseTests(order.testsJson)}</td>
                            <td>{getLabStatusBadge(order.status)}</td>
                            <td>{order.collectedAt ? formatDate(order.collectedAt) : 'Pending Collection'}</td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                {/* Pagination Controls */}
                {totalPages > 1 && (
                  <div className="pagination-bar" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '16px', padding: '16px', borderTop: '1px solid var(--color-border)' }}>
                    <span className="pagination-info" style={{ fontSize: '0.8rem', color: 'var(--color-text-secondary)' }}>
                      Showing <strong>{startIndex + 1}</strong> to <strong>{Math.min(startIndex + itemsPerPage, totalItems)}</strong> of <strong>{totalItems}</strong> entries
                    </span>
                    <div className="pagination-buttons" style={{ display: 'flex', gap: '4px' }}>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => setCurrentPage(prev => Math.max(prev - 1, 1))}
                        disabled={currentPage === 1}
                      >
                        Previous
                      </button>
                      {Array.from({ length: totalPages }, (_, i) => i + 1).map(page => (
                        <button
                          key={page}
                          type="button"
                          className={`btn ${currentPage === page ? 'btn-primary' : 'btn-secondary'} btn-sm`}
                          onClick={() => setCurrentPage(page)}
                        >
                          {page}
                        </button>
                      ))}
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => setCurrentPage(prev => Math.min(prev + 1, totalPages))}
                        disabled={currentPage === totalPages}
                      >
                        Next
                      </button>
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        {/* Right Column: Critical Reports List */}
        <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
          <div className="card-header" style={{ borderBottom: '1px solid var(--color-border)', paddingBottom: '16px' }}>
            <h3 style={{ display: 'flex', alignItems: 'center', gap: '8px', margin: 0 }}>
              <AlertOctagon size={18} style={{ color: '#ef4444' }} />
              Critical Reports
            </h3>
          </div>
          <div className="card-body" style={{ padding: '16px', flex: 1, maxHeight: '420px', overflowY: 'auto' }}>
            {criticalResults.length === 0 ? (
              <div className="empty-state" style={{ padding: '32px 0' }}>
                <p style={{ color: 'var(--color-text-secondary)', fontSize: '0.85rem' }}>
                  No critical results reported.
                </p>
              </div>
            ) : (
              <div className="activity-list">
                {criticalResults.map((result) => {
                  const patientName = getPatientNameForOrder(result.labOrderId);
                  return (
                    <div key={result.resultId} className="critical-item">
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                        <p style={{ fontWeight: 600, fontSize: '0.85rem', color: 'var(--color-text)' }}>
                          {patientName}
                        </p>
                        <span className="badge badge-danger" style={{ fontSize: '0.65rem', padding: '2px 6px', textTransform: 'uppercase' }}>
                          Critical
                        </span>
                      </div>
                      <div style={{ marginTop: '8px', fontSize: '0.8rem', color: 'var(--color-text-secondary)' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '2px' }}>
                          <span>Test:</span>
                          <span style={{ fontWeight: 600, color: 'var(--color-text)' }}>{result.testCode}</span>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '2px' }}>
                          <span>Value:</span>
                          <span style={{ fontWeight: 700, color: '#ef4444' }}>{result.value} {result.units}</span>
                        </div>
                      </div>
                      <span style={{ fontSize: '0.7rem', color: 'var(--color-text-muted)', display: 'block', marginTop: '8px', textAlign: 'right' }}>
                        Reported on {formatDate(result.reportedAt)} at {formatTime(result.reportedAt)}
                      </span>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
