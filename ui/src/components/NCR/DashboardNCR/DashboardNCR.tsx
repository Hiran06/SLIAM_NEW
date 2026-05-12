import React from 'react';

import { Outlet } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import Footer from '../../Footer/Footer';
import Sidebar from '../../Sidebar/Sidebar';
import './DashboardNCR.scss';

const DashboardNCR: React.FC = () => {
  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.admin, UserRole.ncrUser]}>
        <div className="sidebar-layout subpixel-antialiased">
          <Sidebar />
          <div className="sidebar-layout-content px-4 pb-5">
            <Outlet />
          </div>
        </div>
      </RequireAuth>
    </PersistLogin>
  );
};

export default DashboardNCR;
