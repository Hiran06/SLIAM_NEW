import React from 'react';

import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';

import AssetMap from './components/AssetMap/AssetMap';
import Login from './components/Login/Login';
import DashboardNCR from './components/NCR/DashboardNCR/DashboardNCR';
import DashboardNCRClient from './components/NCRClient/DashboardNCRClient/DashboardNCRClient';
import { NCRRoutes, routeType, NCRClientRoutes } from './Routes/RouteRoles';

const App = () => {
  return (
    <>
      <main>
        <Router>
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
        </Router>
      </main>
    </>
  );
};

export default App;
