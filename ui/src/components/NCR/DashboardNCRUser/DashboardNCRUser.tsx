import React from 'react';

import { Outlet } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import { TourProvider } from '../../../Context/TourContext';
import { GuidedTour } from '../../GuidedTour';
import Sidebar from '../../Sidebar/Sidebar';

const DashboardNCRUser: React.FC = () => {
  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.ncrUser]}>
        <TourProvider>
          <div className="sidebar-layout">
            <Sidebar />
            <div className="sidebar-layout-content">
              <section className="content">
                <Outlet />
              </section>
            </div>
          </div>
          <GuidedTour />
        </TourProvider>
      </RequireAuth>
    </PersistLogin>
  );
};

export default DashboardNCRUser;
