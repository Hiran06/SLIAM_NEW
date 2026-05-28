import React from 'react';

import { Outlet } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import { TourProvider } from '../../../Context/TourContext';
import Footer from '../../Footer/Footer';
import { GuidedTour } from '../../GuidedTour';
import Sidebar from '../../Sidebar/Sidebar';

import './DashboardNCRClient.scss';

const DashboardNCRClient: React.FC = () => {
  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.client]}>
        <TourProvider>
          <div className="sidebar-layout">
            <Sidebar />
            <div className="sidebar-layout-content">
              <section className="content">
                <Outlet />
              </section>
              <Footer />
            </div>
          </div>
          <GuidedTour />
        </TourProvider>
      </RequireAuth>
    </PersistLogin>
  );
};

export default DashboardNCRClient;
