import React from 'react';

import { Outlet } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import Footer from '../../Footer/Footer';
import Sidebar from '../../Sidebar/Sidebar';

import './DashboardNCRClient.scss';

const DashboardNCRClient: React.FC = () => {
  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.client]}>
        <div className="sidebar-layout">
          <Sidebar />
          <div className="sidebar-layout-content">
            <section className="content">
              <Outlet />
            </section>
            <Footer />
          </div>
        </div>
      </RequireAuth>
    </PersistLogin>
  );
};

export default DashboardNCRClient;
