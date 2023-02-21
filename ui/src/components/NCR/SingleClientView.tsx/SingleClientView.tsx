import React from 'react';

import { Breadcrumb, Col, Menu, Row } from 'antd';
import { Link, Outlet, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../routes/Routes';

const SingleClientView: React.FC = () => {
  const location = useLocation();
  return (
    <>
      <div className="client-dashboard" style={{ marginTop: '20px' }}>
        <Row>
          <Col span={24}>
            <h1 className="page-title customer-name-container">
              Customer Account Name
            </h1>
          </Col>
        </Row>
        <Row>
          <Col span={24}>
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
                  Client Dashboard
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
            </Menu>
          </Col>
        </Row>
        <Outlet />
      </div>
    </>
  );
};
export default SingleClientView;
