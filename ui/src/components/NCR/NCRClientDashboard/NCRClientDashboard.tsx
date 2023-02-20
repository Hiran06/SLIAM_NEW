import React, { useState } from 'react';

import {
  AppstoreOutlined,
  MailOutlined,
  SettingOutlined,
} from '@ant-design/icons';
import { Menu, TabsProps, Tabs, Breadcrumb, Row, Col, Card } from 'antd';
import { Link, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../routes/Routes';
import './NCRClientDashboard.scss';
import ClientAssets from '../../NCRClient/ClientAssets/ClientAssets';
import ClientContracts from '../../NCRClient/ClientContracts/ClientContracts';
import ClientInfo from '../../NCRClient/ClientInfo/ClientInfo';
import ClientServices from '../../NCRClient/ClientServices/ClientServices';
import NCRClientHome from '../../NCRClient/NCRClientHome/NCRClientHome';

const NCRClientDashboard: React.FC = () => {
  const location = useLocation();

  return (
    <div className="client-dashboard">
      <Row gutter={20} className="breadcrumb">
        <Col span={24}>
          <Breadcrumb>
            <Breadcrumb.Item>Home</Breadcrumb.Item>
            <Breadcrumb.Item>Customer Account</Breadcrumb.Item>
          </Breadcrumb>
        </Col>
      </Row>

      <Row gutter={20} className="h-full">
        <Col span={24}>
          <h1 className="page-title">Customer Account Name</h1>
          <Menu mode="horizontal" theme="light" className="main-nav">
            <Menu.Item key="home">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_PROFILE}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_PROFILE}
              >
                Client Home
              </Link>
            </Menu.Item>
            <Menu.Item key="assets">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_PROFILE_ASSETS}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_PROFILE_ASSETS}
              >
                Assets
              </Link>
            </Menu.Item>
            <Menu.Item key="contracts">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_PROFILE_CONTRACTS}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_PROFILE_CONTRACTS}
              >
                Contracts
              </Link>
            </Menu.Item>
            {/* <Menu.Item key="clients">
                <Link
                  className={
                    location.pathname === `${ROUTES.CLIENTS}` ? 'active' : ''
                  }
                  to={ROUTES.CLIENTS}
                >
                  Clients
                </Link>
              </Menu.Item> */}
          </Menu>
        </Col>
      </Row>
    </div>
  );
};

export default NCRClientDashboard;
