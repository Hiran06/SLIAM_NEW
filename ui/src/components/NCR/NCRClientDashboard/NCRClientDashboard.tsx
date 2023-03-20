import React, { useState } from 'react';

import {
  AppstoreOutlined,
  MailOutlined,
  SettingOutlined,
} from '@ant-design/icons';
import { Menu, Breadcrumb, Row, Col } from 'antd';
import './NCRClientDashboard.scss';
import { Link, useLocation, Outlet } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import * as ROUTES from '../../../Routes/Routes';

const NCRClientDashboard: React.FC = () => {
  const [current, setCurrent] = useState('mail');
  const customerID: string = window.location.pathname.split('/').slice(-2)[0];
  const location = useLocation();
  const { singleClient } = useClient();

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
          <Menu mode="horizontal" theme="light" className="main-nav">
            <Menu.Item key="overview">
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
            </Menu.Item>
            <Menu.Item key="client-assets">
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
            </Menu.Item>
            <Menu.Item key="client-contracts">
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
            </Menu.Item>
            <Menu.Item key="sites">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_SITES}` ? 'active' : ''
                }
                to={ROUTES.CLIENT_SITES}
              >
                Client Sites
              </Link>
            </Menu.Item>
            <Menu.Item key="client-info">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_PROFILE_INFO}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_PROFILE_INFO}
              >
                Client Information
              </Link>
            </Menu.Item>
          </Menu>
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
