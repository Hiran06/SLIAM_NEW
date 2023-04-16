/* eslint-disable no-return-assign */
import React from 'react';

import { useKeycloak } from '@react-keycloak/web';
import { Button, Result, Row, Col, Layout } from 'antd';
import { useNavigate } from 'react-router-dom';

import * as ROUTES from '../../Routes/Routes';
import MainHeader from '../Header/Header';

import './NotFoundPage.style.scss';

const NotFoundPage: React.FC = () => {
  const { keycloak } = useKeycloak();
  const isLoggedIn = keycloak.authenticated;
  const { Header, Content } = Layout;
  const navigate = useNavigate();
  return (
    <div className="site-layout">
      <Header>
        <Row>
          <Col span={24}>
            <MainHeader />
            <Result
              status="404"
              title="404"
              subTitle="Sorry, the page you visited does not exist."
              extra={
                !isLoggedIn ? (
                  <>
                    <Button
                      onClick={() => navigate('/')}
                      type="primary"
                      size="large"
                    >
                      Go to Login
                    </Button>
                  </>
                ) : (
                  <Button
                    onClick={() =>
                      keycloak.login({
                        redirectUri:
                          process.env.REACT_APP_REDIRECT_URI +
                          ROUTES.DASHBOARD_NCR,
                      })
                    }
                    type="primary"
                    size="small"
                  >
                    Back to Home
                  </Button>
                )
              }
            />
          </Col>
        </Row>
      </Header>
    </div>
  );
};

export default NotFoundPage;
