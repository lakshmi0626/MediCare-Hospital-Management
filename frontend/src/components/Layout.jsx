import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity,
  BarChart3,
  Bell,
  Calendar,
  ChevronRight,
  ClipboardList,
  CreditCard,
  FileText,
  FlaskConical,
  HeartPulse,
  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  Pill,
  Settings,
  Stethoscope,
  Sun,
  UserCheck,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import { formatDateTime, ROLE_LABELS } from '../utils/format';

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PHARMACIST', 'LAB_TECH', 'PATIENT'] },
  { to: '/patients', label: 'Patients', icon: Users, roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PHARMACIST', 'LAB_TECH'] },
  { to: '/doctors', label: 'Doctors & Schedule', icon: Stethoscope, roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PATIENT'] },
  { to: '/appointments', label: 'Appointments', icon: Calendar, roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PATIENT'] },
  { to: '/consultation', label: 'Doctor Consultation', icon: HeartPulse, roles: ['ADMIN', 'DOCTOR'] },
  { to: '/nurse-station', label: 'Nurse & Wards', icon: Activity, roles: ['ADMIN', 'NURSE', 'DOCTOR'] },
  { to: '/prescriptions', label: 'Prescriptions', icon: ClipboardList, roles: ['ADMIN', 'DOCTOR', 'NURSE', 'PHARMACIST', 'PATIENT'] },
  { to: '/pharmacy', label: 'Pharmacy & Stock', icon: Pill, roles: ['ADMIN', 'PHARMACIST'] },
  { to: '/laboratory', label: 'Laboratory', icon: FlaskConical, roles: ['ADMIN', 'LAB_TECH', 'DOCTOR', 'NURSE', 'RECEPTIONIST', 'PATIENT'] },
  { to: '/billing', label: 'Billing & Payments', icon: CreditCard, roles: ['ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'PATIENT'] },
  { to: '/reports', label: 'Reports & Analytics', icon: BarChart3, roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'PHARMACIST', 'LAB_TECH'] },
  { to: '/admin-setup', label: 'Hospital Admin', icon: Settings, roles: ['ADMIN'] },
  { to: '/my-records', label: 'My Medical History', icon: FileText, roles: ['PATIENT'] },
];

export default function Layout() {
  const { user, logout, darkMode, toggleDarkMode } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const location = useLocation();
  const navigate = useNavigate();

  const fetchNotifications = () => {
    api
      .get('/notifications')
      .then((res) => {
        setNotifications(res.data.items || []);
        setUnreadCount(res.data.unreadCount || 0);
      })
      .catch(() => {});
  };

  useEffect(() => {
    fetchNotifications();
  }, [location.pathname]);

  useEffect(() => {
    if (!notifOpen && !sidebarOpen) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setNotifOpen(false);
        setSidebarOpen(false);
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [notifOpen, sidebarOpen]);

  const handleMarkRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    fetchNotifications();
  };

  const handleMarkAllRead = async () => {
    await api.post('/notifications/read-all');
    fetchNotifications();
  };

  const visibleNav = NAV_ITEMS.filter((item) => item.roles.includes(user?.role));

  const currentNav = visibleNav.find((n) => location.pathname.startsWith(n.to));
  const breadcrumbLabel = currentNav ? currentNav.label : location.pathname.replace('/', '') || 'Dashboard';

  return (
    <div className="min-h-screen flex bg-[#F5F7F6] dark:bg-[#0B1411] text-slate-900 dark:text-slate-100">
      {/* Mobile Sidebar Backdrop */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/40 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed lg:static inset-y-0 left-0 z-40 w-64 shrink-0 bg-white dark:bg-[#111E19] border-r border-slate-200/80 dark:border-emerald-950 flex flex-col transition-transform duration-200 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-100 dark:border-emerald-950">
          <Link to="/dashboard" className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-emerald-800 flex items-center justify-center text-white font-bold shadow-xs">
              M+
            </div>
            <div>
              <span className="font-bold text-slate-900 dark:text-white tracking-tight block leading-none">
                MediCare
              </span>
              <span className="text-[11px] text-emerald-700 dark:text-emerald-400 font-medium">
                Hospital Platform
              </span>
            </div>
          </Link>
          <button
            type="button"
            className="lg:hidden p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 dark:hover:bg-emerald-900/40"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close navigation menu"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav aria-label="Primary navigation" className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {visibleNav.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-emerald-800 text-white shadow-xs'
                      : 'text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950/60 hover:text-emerald-900 dark:hover:text-emerald-200'
                  }`
                }
              >
                <Icon className="w-4 h-4 shrink-0" />
                <span className="truncate">{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="p-3 border-t border-slate-100 dark:border-emerald-950 space-y-1">
          <NavLink
            to="/profile"
            onClick={() => setSidebarOpen(false)}
            className={({ isActive }) =>
              `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                isActive
                  ? 'bg-emerald-800 text-white'
                  : 'text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950/60'
              }`
            }
          >
            <UserCheck className="w-4 h-4 shrink-0" />
            <span>My Profile</span>
          </NavLink>
          <button
            type="button"
            onClick={() => {
              logout();
              navigate('/login');
            }}
            className="w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium text-rose-700 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/40 transition-colors cursor-pointer"
          >
            <LogOut className="w-4 h-4 shrink-0" />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Topbar */}
        <header className="h-16 bg-white dark:bg-[#111E19] border-b border-slate-200/80 dark:border-emerald-950 px-4 lg:px-8 flex items-center justify-between gap-4 sticky top-0 z-20">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-xl border border-slate-200 dark:border-emerald-900 text-slate-600 dark:text-slate-300"
              aria-label="Open menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-1.5 text-sm text-slate-500 dark:text-slate-400 truncate">
              <Link to="/dashboard" className="hover:text-emerald-800 dark:hover:text-emerald-300 font-medium">
                MediCare
              </Link>
              <ChevronRight className="w-4 h-4 shrink-0" />
              <span className="font-semibold text-slate-900 dark:text-white truncate">{breadcrumbLabel}</span>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={toggleDarkMode}
              className="p-2 rounded-xl border border-slate-200 dark:border-emerald-900/70 text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950/50 transition-colors cursor-pointer"
              aria-label="Toggle dark mode"
              title="Toggle theme"
            >
              {darkMode ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>

            {/* Notifications */}
            <div className="relative">
              <button
                type="button"
                onClick={() => setNotifOpen((o) => !o)}
                className="relative p-2 rounded-xl border border-slate-200 dark:border-emerald-900/70 text-slate-600 dark:text-slate-300 hover:bg-emerald-50 dark:hover:bg-emerald-950/50 transition-colors cursor-pointer"
                aria-label="Notifications"
                aria-expanded={notifOpen}
                aria-haspopup="true"
              >
                <Bell className="w-4 h-4" />
                {unreadCount > 0 && (
                  <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-emerald-700 text-white text-[10px] font-bold flex items-center justify-center">
                    {unreadCount > 9 ? '9+' : unreadCount}
                  </span>
                )}
              </button>

              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 card-surface shadow-xl z-50 overflow-hidden">
                  <div className="px-4 py-3 border-b border-slate-100 dark:border-emerald-900/50 flex items-center justify-between">
                    <span className="text-sm font-semibold">Notifications</span>
                    {unreadCount > 0 && (
                      <button
                        type="button"
                        onClick={handleMarkAllRead}
                        className="text-xs text-emerald-700 dark:text-emerald-400 font-medium hover:underline cursor-pointer"
                      >
                        Mark all read
                      </button>
                    )}
                  </div>
                  <div className="max-h-72 overflow-y-auto divide-y divide-slate-100 dark:divide-emerald-950">
                    {notifications.length === 0 ? (
                      <p className="p-4 text-xs text-slate-500 text-center">No notifications</p>
                    ) : (
                      notifications.map((n) => (
                        <button
                          key={n.id}
                          type="button"
                          onClick={() => {
                            if (!n.readFlag) handleMarkRead(n.id);
                            if (n.linkPath) navigate(n.linkPath);
                            setNotifOpen(false);
                          }}
                          className={`w-full text-left p-3.5 cursor-pointer hover:bg-emerald-50/50 dark:hover:bg-emerald-950/30 ${
                            !n.readFlag ? 'bg-emerald-50/30 dark:bg-emerald-950/20' : ''
                          }`}
                        >
                          <div className="flex items-start justify-between gap-2">
                            <p className="text-xs font-semibold text-slate-900 dark:text-white">{n.title}</p>
                            {!n.readFlag && <span className="w-2 h-2 rounded-full bg-emerald-600 mt-1 shrink-0" />}
                          </div>
                          <p className="text-xs text-slate-600 dark:text-slate-300 mt-1">{n.message}</p>
                          <p className="text-[11px] text-slate-400 mt-1">{formatDateTime(n.createdAt)}</p>
                        </button>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* User Badge */}
            <Link
              to="/profile"
              className="flex items-center gap-2.5 pl-2 pr-3 py-1.5 rounded-xl border border-slate-200 dark:border-emerald-900/70 hover:bg-emerald-50/60 dark:hover:bg-emerald-950/50 transition-colors"
            >
              <div className="w-7 h-7 rounded-lg bg-emerald-100 dark:bg-emerald-900 text-emerald-800 dark:text-emerald-200 flex items-center justify-center text-xs font-bold">
                {user?.fullName?.charAt(0) || 'U'}
              </div>
              <div className="hidden sm:block text-left">
                <p className="text-xs font-semibold text-slate-900 dark:text-white leading-tight">
                  {user?.fullName}
                </p>
                <p className="text-[11px] text-emerald-700 dark:text-emerald-400 leading-tight">
                  {ROLE_LABELS[user?.role] || user?.role}
                </p>
              </div>
            </Link>
          </div>
        </header>

        {/* Page Body */}
        <main className="flex-1 p-4 lg:p-8 max-w-[1440px] w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
