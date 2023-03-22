import React, { useState } from 'react';

import {
  AppstoreOutlined,
  MailOutlined,
  SettingOutlined,
} from '@ant-design/icons';
import { Menu, Breadcrumb, Row, Col, MenuProps } from 'antd';
import './NCRClientDashboard.scss';
import { Link, useLocation, Outlet } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import * as ROUTES from '../../../Routes/Routes';

const NCRClientDashboard: React.FC = () => {
  const [current, setCurrent] = useState('mail');
  const customerID: string = window.location.pathname.split('/').slice(-2)[0];
  const location = useLocation();
  const { singleClient } = useClient();

  const menuItems: MenuProps['items'] = [
    {
      key: '1',
      label: (
        <Link
          className={
            location.pathname ===
            `${`${ROUTES.DASHBOARD_NCR}/customers/${customerID}/${ROUTES.CLIENT_OVERVIEW}`}`
              ? 'active'
              : ''
          }
          to={ROUTES.CLIENT_OVERVIEW}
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
            location.pathname === `${ROUTES.CLIENT_PROFILE_ASSETS}`
              ? 'active'
              : ''
          }
          to={ROUTES.CLIENT_PROFILE_ASSETS}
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
            location.pathname === `${ROUTES.CLIENT_PROFILE_CONTRACTS}`
              ? 'active'
              : ''
          }
          to={ROUTES.CLIENT_PROFILE_CONTRACTS}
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
            location.pathname === `${ROUTES.CLIENT_SITES}` ? 'active' : ''
          }
          to={ROUTES.CLIENT_SITES}
        >
          Client Sites
        </Link>
      ),
    },
  ];

  return (
    <div className="client-dashboard">
      <Row gutter={20} className="breadcrumb">
        <Col span={24}>
          <Breadcrumb style={{ margin: '16px 0' }}>
            <Breadcrumb.Item>
              <Link to={ROUTES.DASHBOARD_NCR}>Home</Link>
            </Breadcrumb.Item>
            <Breadcrumb.Item>
              <Link to={`${ROUTES.DASHBOARD_NCR}/${ROUTES.CUSTOMERS}`}>
                Customers
              </Link>
            </Breadcrumb.Item>
            <Breadcrumb.Item>
              Customer: {singleClient?.customerName}
            </Breadcrumb.Item>
          </Breadcrumb>
        </Col>
      </Row>

      <Row>
        <Col span={24} className="client-header" id="clientNav">
          <h1 className="page-title">{singleClient?.customerName}</h1>
        </Col>
        <Col span={24}>
          <Menu
            mode="horizontal"
            theme="light"
            className="main-nav"
            items={menuItems}
          />
        </Col>
      </Row>
      <Row>
        <Col span={24} className="dashboard-outlet">
          <br />
          <Outlet />
        </Col>
      </Row>
    </div>
  );
};

export default NCRClientDashboard;
