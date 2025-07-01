/* eslint-disable import/no-extraneous-dependencies */
import React from 'react';

import { PublicClientApplication } from '@azure/msal-browser';
import { MsalProvider } from '@azure/msal-react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ReactQueryDevtools } from '@tanstack/react-query-devtools';
import { ConfigProvider } from 'antd';
import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';

import Login from './components/Login/Login';
import DashboardNCR from './components/NCR/DashboardNCR/DashboardNCR';
import NCRClientDashboard from './components/NCR/NCRClientDashboard/NCRClientDashboard';
import DashboardNCRClient from './components/NCRClient/DashboardNCRClient/DashboardNCRClient';
import NotFoundPage from './components/NotFoundPage/NotFoundPage';
import { ScrollToTop } from './components/ScrollToTop/ScrollToTop';
import { ClientProvider } from './Context/ClientContextProvider';
import { NCRRoutes, routeType, NCRClientRoutes } from './Routes/RouteRoles';
import * as ROUTES from './Routes/Routes';
import { msalConfig } from './utils/authConfig';

const msalInstance = new PublicClientApplication(msalConfig);

const App = () => {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        refetchOnWindowFocus: false,
        retry: false,
        staleTime: 600000,
        enabled: true,
      },
    },
  });

  return (
    <>
      <main>
        <Router>
          <MsalProvider instance={msalInstance}>
            <ConfigProvider
              theme={{
                token: {
                  // Seed Token
                  colorPrimary: '#004E42',
                  colorLink: '#004E42',
                  fontFamily: 'Sora, sans-serif',
                  fontSize: 14,
                  colorLinkHover: '#004E42',
                },
              }}
            >
              <QueryClientProvider client={queryClient}>
                <ClientProvider>
                  <ScrollToTop />
                  <Routes>
                    <Route path="/" element={<Login />} />
                    <Route path="*" element={<NotFoundPage />} />
                    <Route path="/ncr" element={<DashboardNCR />}>
                      {NCRRoutes.map((route) => {
                        if (route.routeType === routeType.ncr)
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
                        {NCRRoutes.map((route) => {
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
                    <Route path="/" element={<DashboardNCRClient />}>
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
                <ReactQueryDevtools initialIsOpen={false} />
              </QueryClientProvider>
            </ConfigProvider>
          </MsalProvider>
        </Router>
      </main>
    </>
  );
};

export default App;
