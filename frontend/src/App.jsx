import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ErrorBoundary from './components/ErrorBoundary';
import ProtectedRoute from './components/ProtectedRoute';
import Layout from './components/Layout';
import LoginPage from './pages/LoginPage';
import DashboardRouter from './pages/DashboardRouter';
import PatientsPage from './pages/PatientsPage';
import PatientProfilePage from './pages/PatientProfilePage';
import DoctorsPage from './pages/DoctorsPage';
import AppointmentsPage from './pages/AppointmentsPage';
import ConsultationPage from './pages/ConsultationPage';
import NurseStationPage from './pages/NurseStationPage';
import PrescriptionsPage from './pages/PrescriptionsPage';
import PharmacyPage from './pages/PharmacyPage';
import LaboratoryPage from './pages/LaboratoryPage';
import BillingPage from './pages/BillingPage';
import ReportsPage from './pages/ReportsPage';
import AdminSetupPage from './pages/AdminSetupPage';
import ProfilePage from './pages/ProfilePage';

export default function App() {
  return (
    <ErrorBoundary>
      <AuthProvider>
        <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <Layout />
              </ProtectedRoute>
            }
          >
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardRouter />} />

            <Route
              path="patients"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PHARMACIST', 'LAB_TECH']}>
                  <PatientsPage />
                </ProtectedRoute>
              }
            />
            <Route path="patients/:id" element={<PatientProfilePage />} />
            <Route
              path="my-records"
              element={
                <ProtectedRoute allowedRoles={['PATIENT']}>
                  <PatientProfilePage />
                </ProtectedRoute>
              }
            />

            <Route path="doctors" element={<DoctorsPage />} />
            <Route path="appointments" element={<AppointmentsPage />} />

            <Route
              path="consultation"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'DOCTOR']}>
                  <ConsultationPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="nurse-station"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'NURSE', 'DOCTOR']}>
                  <NurseStationPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="prescriptions"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'DOCTOR', 'NURSE', 'PHARMACIST', 'PATIENT']}>
                  <PrescriptionsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="pharmacy"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'PHARMACIST']}>
                  <PharmacyPage />
                </ProtectedRoute>
              }
            />
            <Route path="laboratory" element={<LaboratoryPage />} />
            <Route
              path="billing"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'PATIENT']}>
                  <BillingPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="reports"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'RECEPTIONIST', 'DOCTOR', 'PHARMACIST', 'LAB_TECH']}>
                  <ReportsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="admin-setup"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminSetupPage />
                </ProtectedRoute>
              }
            />
            <Route path="profile" element={<ProfilePage />} />
          </Route>
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
    </ErrorBoundary>
  );
}
