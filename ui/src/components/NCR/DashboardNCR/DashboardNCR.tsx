import React from 'react';

import { Outlet } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import { TourProvider } from '../../../Context/TourContext';
import { GuidedTour } from '../../GuidedTour';
import Sidebar from '../../Sidebar/Sidebar';
import './DashboardNCR.scss';

const DashboardNCR: React.FC = () => {
  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.admin, UserRole.ncrUser]}>
        <TourProvider>
          <div className="sidebar-layout subpixel-antialiased">
            <Sidebar />
            <div className="sidebar-layout-content px-4 pb-5">
              <Outlet />
            </div>
          </div>
          <GuidedTour />
        </TourProvider>
      </RequireAuth>
    </PersistLogin>
  );
};

export default DashboardNCR;
