import React, { useEffect, useState } from 'react';

import { Menu, Row, Col, MenuProps } from 'antd';
import './NCRClientDashboard.scss';
import { Link, Outlet, useLocation } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import { useClient } from '../../../Context/ClientContextProvider';
import * as ROUTES from '../../../Routes/Routes';
import Loader from '../../Loader/Loader';

const NCRClientDashboard: React.FC = () => {
  const customerID: string = sessionStorage.getItem('customer') as string;
  const location = useLocation();
  const { singleClient, refetch } = useClient();

  const menuItems = [
    {
      key: '1',
      label: (
        <Link
          className={
            location.pathname.includes(ROUTES.CLIENT_OVERVIEW) ? 'active' : ''
          }
          to={ROUTES.CLIENT_OVERVIEW}
          replace
        >
          Client Home
        </Link>
      ),
    },
    {
      key: '2',
      label: (
        <Link
          className={
            location.pathname.includes(ROUTES.CLIENT_PROFILE_ASSETS)
              ? 'active'
              : ''
          }
          to={ROUTES.CLIENT_PROFILE_ASSETS}
          replace
        >
          Client Assets
        </Link>
      ),
    },
    {
      key: '3',
      label: (
        <Link
          className={
            location.pathname.includes(ROUTES.CLIENT_PROFILE_CONTRACTS)
              ? 'active'
              : ''
          }
          to={ROUTES.CLIENT_PROFILE_CONTRACTS}
          replace
        >
          Client Contracts
        </Link>
      ),
    },
    {
      key: '4',
      label: (
        <Link
          className={
            location.pathname.includes(ROUTES.CLIENT_SITES) ? 'active' : ''
          }
          to={ROUTES.CLIENT_SITES}
          replace
        >
          Client Sites
        </Link>
      ),
    },
  ];

  useEffect(() => {
    if (customerID.length > 0) {
      refetch();
    }
  }, [customerID]);

  if (!singleClient) {
    return <Loader location="client-dashboard" />;
  }

  return (
    <div className="client-dashboard">
      <PersistLogin>
        <RequireAuth allowedRoles={[UserRole.client, UserRole.admin]}>
          <Row>
            <Col span={24} className="client-header" id="clientNav">
              <span className="mb-8">
                <h1 className="page-title">{singleClient?.customerName}</h1>
                <h2>{singleClient?.customerNbr}</h2>
              </span>
              {/* <Menu
                mode="horizontal"
                theme="light"
                className="main-nav"
                items={menuItems}
                selectable={false}
              /> */}
              <div className="flex items-center justify-start gap-10 client-home-menu pl-5 py-3 text-ncr-brand-dark-teal">
                {menuItems.map((item) => (
                  <div key={item.key}>{item.label}</div>
                ))}
              </div>
            </Col>
          </Row>
          <Row>
            <Col span={24} className="dashboard-outlet">
              <br />
              <Outlet />
            </Col>
          </Row>
        </RequireAuth>
      </PersistLogin>
    </div>
  );
};

export default NCRClientDashboard;
