import React, { useState } from 'react';

import { BellOutlined, UserOutlined } from '@ant-design/icons';
import { Layout, Menu } from 'antd';
import { Link, Outlet, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../Routes/Routes';
import Footer from '../../Footer/Footer';
import MainHeader from '../../Header/Header';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;
const { Header, Content } = Layout;

const DashboardNCRClient: React.FC = () => {
  const location = useLocation();

  return (
    <Layout className="site-layout">
      <Layout>
        <Header>
          <MainHeader />
          <div
            style={{
              float: 'left',
              color: '#fff',
              padding: '0 1rem',
              background: '#333',
            }}
          >
            Company Name
          </div>
          <Menu mode="horizontal" theme="dark" className="main-nav">
            <Menu.Item key="home">
              <Link
                className={
                  location.pathname === `${ROUTES.DASHBOARD_NCR_CLIENT}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.DASHBOARD_NCR_CLIENT}
              >
                Home
              </Link>
            </Menu.Item>
            <Menu.Item key="assets">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_ASSETS}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_ASSETS}
              >
                Assets
              </Link>
            </Menu.Item>
            <Menu.Item key="contracts">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_CONTRACTS}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_CONTRACTS}
              >
                Contracts
              </Link>
            </Menu.Item>
            <Menu.Item key="services">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_SERVICES}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_SERVICES}
              >
                Services
              </Link>
            </Menu.Item>
            <Menu.Item key="client-info">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_INFO}` ? 'active' : ''
                }
                to={ROUTES.CLIENT_INFO}
              >
                Client Information
              </Link>
            </Menu.Item>
          </Menu>
        </Header>
      </Layout>
      <Content
        style={{
          margin: '24px 16px',
          padding: 24,
          minHeight: 280,
          background: '#fff',
        }}
      >
        <Outlet />
      </Content>
      <Footer />
    </Layout>
  );
};

export default DashboardNCRClient;
