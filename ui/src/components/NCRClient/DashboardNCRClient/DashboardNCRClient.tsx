import React, { useState } from 'react';

import { BellOutlined, UserOutlined } from '@ant-design/icons';
import { Col, Layout, Menu, Row } from 'antd';
import { Link, Outlet, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../routes/Routes';
import Footer from '../../Footer/Footer';
import MainHeader from '../../Header/Header';

import './DashboardNCRClient.scss';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;
const { Header, Content } = Layout;

const DashboardNCRClient: React.FC = () => {
  const location = useLocation();

  return (
    <div className="site-layout">
      <Header>
        <Row>
          <Col span={24}>
            <MainHeader />
            <Menu mode="horizontal" theme="light" className="main-nav">
              <Menu.Item key="logo" disabled className="company-name">
                Company Name
              </Menu.Item>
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
                    location.pathname === `${ROUTES.CLIENT_INFO}`
                      ? 'active'
                      : ''
                  }
                  to={ROUTES.CLIENT_INFO}
                >
                  Client Information
                </Link>
              </Menu.Item>
            </Menu>
          </Col>
        </Row>
      </Header>
      <section className="content">
        <Outlet />
      </section>
      <Footer />
    </div>
  );
};

export default DashboardNCRClient;
