import React, { useState } from 'react';

import { ReactKeycloakProvider } from '@react-keycloak/web';
import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';

import AuthProvider from './auth/AuthProvider';
import Login from './components/Login/Login';
import DashboardNCR from './components/NCR/DashboardNCR/DashboardNCR';
import NCRClientDashboard from './components/NCR/NCRClientDashboard/NCRClientDashboard';
import NCRUserProfileWrapper from './components/NCR/NCRUserProfile/NCRUserProfileWrapper';
import DashboardNCRClient from './components/NCRClient/DashboardNCRClient/DashboardNCRClient';
import NotFoundPage from './components/NotFoundPage/NotFoundPage';
import { ScrollToTop } from './components/ScrollToTop/ScrollToTop';
import { ClientProvider } from './Context/ClientContextProvider';
import keycloak from './Keycloak';
import { NCRRoutes, routeType, NCRClientRoutes } from './Routes/RouteRoles';
import * as ROUTES from './Routes/Routes';

const App = () => {
  const [userIsAuthenticated, setUserIsAuthenticated] = useState<
    boolean | null
  >(null);

  const eventLogger = (event: unknown, error: unknown) => {
    console.log('onKeycloakEvent', event, error);
  };

  const tokenLogger = (tokens: unknown) => {
    console.log('onKeycloakTokens', tokens);
  };

  return (
    <>
      <main>
        <ReactKeycloakProvider authClient={keycloak} onEvent={eventLogger}>
          <Router>
            <ClientProvider>
              <ScrollToTop />
              <Routes>
                <Route path="/" element={<Login />} />
                <Route path="*" element={<NotFoundPage />} />
                <Route path="/ncr" element={<DashboardNCR />}>
                  {NCRRoutes.map((route) => {
                    if (
                      route.routeType === routeType.ncr ||
                      route.routeType === routeType.ncrClient
                    )
                      return (
                        <Route
                          key={routeType.ncr}
                          path={route.path}
                          element={route.element}
                        />
                      );
                  })}
                  {/* NESTED PROJECT ROUTES */}

                  <Route
                    path={ROUTES.CLIENT_PROFILE}
                    element={<NCRClientDashboard />}
                  >
                    {NCRRoutes.map((route, index: any) => {
                      if (route.routeType === routeType.client)
                        return (
                          <Route
                            key={routeType.client}
                            path={route.path}
                            element={route.element}
                          />
                        );
                    })}
                  </Route>
                  <Route
                    path={ROUTES.USER_PROFILE}
                    element={<NCRUserProfileWrapper />}
                  >
                    {NCRRoutes.map((route, index: any) => {
                      if (route.routeType === routeType.client)
                        return (
                          <Route
                            key={routeType.client}
                            path={route.path}
                            element={route.element}
                          />
                        );
                    })}
                  </Route>
                </Route>
                <Route path="/dashboard" element={<DashboardNCRClient />}>
                  {NCRClientRoutes.map((route) => {
                    if (route.routeType === routeType.ncrClient)
                      return (
                        <Route
                          key={routeType.ncrClient}
                          path={route.path}
                          element={route.element}
                        />
                      );
                  })}
                </Route>
              </Routes>
            </ClientProvider>
          </Router>
        </ReactKeycloakProvider>
      </main>
    </>
  );
};

export default App;
