import React, { useState } from 'react';

import { BellOutlined, UserOutlined } from '@ant-design/icons';
import { Avatar, Col, Dropdown, Layout, Menu, MenuProps, Row } from 'antd';
import { Link, Outlet, useLocation } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import * as ROUTES from '../../../Routes/Routes';
import Footer from '../../Footer/Footer';
import MainHeader from '../../Header/Header';

import './DashboardNCRClient.scss';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;
const { Header, Content } = Layout;

const DashboardNCRClient: React.FC = () => {
  const location = useLocation();
  const { singleClient } = useClient();

  const items: MenuProps['items'] = [
    {
      key: '1',
      label: (
        <Link
          className={
            location.pathname === `${ROUTES.CLIENT_USER_PROFILE}`
              ? 'active'
              : ''
          }
          to={ROUTES.CLIENT_USER_PROFILE}
        >
          My Profile
        </Link>
      ),
    },
    {
      key: '2',
      label: (
        <Link className={location.pathname === `${'/'}` ? 'active' : ''} to="/">
          Logout
        </Link>
      ),
    },
  ];

  return (
    <div className="site-layout">
      <Header>
        <Row>
          <Col span={24}>
            <MainHeader />
            <Menu mode="horizontal" theme="light" className="main-nav">
              <Menu.Item key="logo" disabled className="company-name">
                {singleClient?.customerName}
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
              <Menu.Item key="sites">
                <Link
                  className={
                    location.pathname === `${ROUTES.CLIENT_SITES}`
                      ? 'active'
                      : ''
                  }
                  to={ROUTES.CLIENT_SITES}
                >
                  Sites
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
              <Menu.Item style={{ marginLeft: 'auto' }} className="avatarMenu">
                <Dropdown menu={{ items }} placement="bottomRight">
                  <Avatar
                    className="UserAvatar"
                    size={45}
                    icon={<UserOutlined />}
                  />
                </Dropdown>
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
