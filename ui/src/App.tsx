import React from 'react';

import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';

import Login from './components/Login/Login';
import DashboardNCR from './components/NCR/DashboardNCR/DashboardNCR';
import NCRClientDashboard from './components/NCR/NCRClientDashboard/NCRClientDashboard';
import NCRUserProfileWrapper from './components/NCR/NCRUserProfile/NCRUserProfileWrapper';
import DashboardNCRClient from './components/NCRClient/DashboardNCRClient/DashboardNCRClient';
import { ScrollToTop } from './components/ScrollToTop/ScrollToTop';
import { ClientProvider } from './Context/ClientContextProvider';
import { NCRRoutes, routeType, NCRClientRoutes } from './Routes/RouteRoles';
import * as ROUTES from './Routes/Routes';

const App = () => {
  return (
    <>
      <main>
        <Router>
          <ClientProvider>
            <ScrollToTop />
            <Routes>
              <Route path="/" element={<Login />} />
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
      </main>
    </>
  );
};

export default App;
