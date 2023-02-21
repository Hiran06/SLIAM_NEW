import React, { useState } from 'react';

import { BellOutlined, UserOutlined } from '@ant-design/icons';
import { Layout, Menu, Row, Col } from 'antd';
import { Link, Outlet, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../routes/Routes';
import Footer from '../../Footer/Footer';
import MainHeader from '../../Header/Header';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;
const { Header, Content } = Layout;

const DashboardNCR: React.FC = () => {
  const location = useLocation();

  console.log('location', location.pathname);
  console.log('location', location.pathname.includes(ROUTES.CLIENTS));

  return (
    <div className="site-layout">
      <Header>
        <Row>
          <Col span={24}>
            <MainHeader />
            <Menu mode="horizontal" theme="light" className="main-nav">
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
              <Menu.Item key="assets">
                <Link
                  className={
                    location.pathname === `${ROUTES.ASSETS}` ? 'active' : ''
                  }
                  to={ROUTES.ASSETS}
                >
                  Assets
                </Link>
              </Menu.Item>
              <Menu.Item key="contracts">
                <Link
                  className={
                    location.pathname === `${ROUTES.CONTRACTS}` ? 'active' : ''
                  }
                  to={ROUTES.CONTRACTS}
                >
                  Contracts
                </Link>
              </Menu.Item>
              <Menu.Item key="clients">
                <Link
                  className={
                    location.pathname.includes(`${ROUTES.CLIENTS}`) === true
                      ? 'active'
                      : ''
                  }
                  to={ROUTES.CLIENTS}
                >
                  Clients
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

export default DashboardNCR;
