/* eslint-disable no-return-assign */
import React from 'react';

import { useKeycloak } from '@react-keycloak/web';
import { Button } from 'antd';

import * as ROUTES from '../../Routes/Routes';

import './NotFoundPage.style.scss';

const NotFoundPage: React.FC = () => {
  const { keycloak } = useKeycloak();
  const isLoggedIn = keycloak.authenticated;

  return (
    <div className="not-found-page">
      <section className="gradient-blur-wrapper">
        <div className="bg-circle is-pricing _1" />
        <div className="bg-circle is-pricing _2" />
      </section>
      <div className="block-container">
        <h1>404</h1>
        <h2>Looks like something went wrong!</h2>
        <section className="cta-container ">
          {!isLoggedIn ? (
            <>
              <Button
                onClick={() => (window.location.href = '/')}
                type="primary"
                size="small"
              >
                Back to Home
              </Button>
              <Button
                onClick={() =>
                  keycloak.login({
                    redirectUri:
                      process.env.REACT_APP_REDIRECT_URI + ROUTES.DASHBOARD_NCR,
                  })
                }
                type="primary"
                size="small"
              >
                Go to Login
              </Button>
            </>
          ) : (
            <Button
              onClick={() =>
                keycloak.login({
                  redirectUri:
                    process.env.REACT_APP_REDIRECT_URI + ROUTES.DASHBOARD_NCR,
                })
              }
              type="primary"
              size="small"
            >
              Back to Home
            </Button>
          )}
        </section>
      </div>
    </div>
  );
};

export default NotFoundPage;
