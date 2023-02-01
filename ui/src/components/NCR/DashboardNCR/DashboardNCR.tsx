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

const DashboardNCR: React.FC = () => {
  const location = useLocation();

  return (
    <Layout className="site-layout">
      <Layout>
        <Header>
          <MainHeader />
          <Menu mode="horizontal" theme="dark" className="main-nav">
            <Menu.Item key="home">
              <Link
                className={
                  location.pathname === `${ROUTES.DASHBOARD_NCR}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.DASHBOARD_NCR}
              >
                Home
              </Link>
            </Menu.Item>
            <Menu.Item key="client-search">
              <Link
                className={
                  location.pathname === `${ROUTES.CLIENT_SEARCH}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.CLIENT_SEARCH}
              >
                Client Search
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

export default DashboardNCR;
