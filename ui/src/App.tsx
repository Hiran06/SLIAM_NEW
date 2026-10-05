/* eslint-disable import/no-extraneous-dependencies */
import React from 'react';

import { PublicClientApplication } from '@azure/msal-browser';
import { MsalProvider } from '@azure/msal-react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ReactQueryDevtools } from '@tanstack/react-query-devtools';
import { ConfigProvider, App as AntdApp } from 'antd';
import {
  createBrowserRouter,
  createRoutesFromElements,
  Route,
  RouterProvider,
  useRouteError,
} from 'react-router-dom';

// import Login from './components/Login/Login';
import MyNCRExternalAuth from './components/Login/MyNCRExternalAuth';
import MyNCRInternalAuth from './components/Login/MyNCRInternalAuth';
import DashboardNCR from './components/NCR/DashboardNCR/DashboardNCR';
import DashboardNCRUser from './components/NCR/DashboardNCRUser/DashboardNCRUser';
import NCRClientDashboard from './components/NCR/NCRClientDashboard/NCRClientDashboard';
import DashboardNCRClient from './components/NCRClient/DashboardNCRClient/DashboardNCRClient';
import NotFoundPage from './components/NotFoundPage/NotFoundPage';
import { ScrollToTop } from './components/ScrollToTop/ScrollToTop';
import { ClientProvider } from './Context/ClientContextProvider';
import { UserPreferencesProvider } from './Context/UserPreferencesProvider';
import {
  NCRRoutes,
  routeType,
  NCRClientRoutes,
  NCRUserRoutes,
} from './Routes/RouteRoles';
import * as ROUTES from './Routes/Routes';
import { msalConfig } from './utils/authConfig';
import ErrorFallback from './components/ErrorFallback/ErrorFallback';

const RouteErrorFallback = () => {
  const error = useRouteError();
  return (
    <ErrorFallback
      error={error instanceof Error ? error : new Error(String(error))}
      resetErrorBoundary={() => {
        window.location.href = '/';
      }}
    />
  );
};

const msalInstance = new PublicClientApplication(msalConfig.internal);
const authType =
  window.location.pathname.split('/').pop() ||
  localStorage.getItem('authType') ||
  '';

const router = createBrowserRouter(
  createRoutesFromElements(
    <>
      <Route path="/" element={<MyNCRInternalAuth />} />
      <Route path="/auth/internal" element={<MyNCRInternalAuth />} />
      <Route path="/auth/external" element={<MyNCRExternalAuth />} />
      <Route path="*" element={<NotFoundPage />} />
      <Route
        path="/ncr"
        element={<DashboardNCR />}
        errorElement={<RouteErrorFallback />}
      >
        {NCRRoutes.map((route) => {
          if (
            Array.isArray(route.routeType) &&
            (route.routeType.includes(routeType.ncr) ||
              route.routeType.includes(routeType.ncrUser))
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

        <Route path={ROUTES.CLIENT_PROFILE} element={<NCRClientDashboard />}>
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
      <Route path="/ncr-user" element={<DashboardNCRUser />}>
        {NCRUserRoutes.map((route) => {
          if (
            Array.isArray(route.routeType) &&
            route.routeType.includes(routeType.ncrUser)
          )
            return (
              <Route
                key={routeType.ncrUser}
                path={route.path}
                element={route.element}
              />
            );
        })}
        <Route path={ROUTES.CLIENT_PROFILE} element={<NCRClientDashboard />}>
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
    </>
  )
);

const EXCLUDED_LAST_LOCATION_PATHS = [
  '/',
  '/auth/internal',
  '/auth/external',
  '/unauthorized',
];

router.subscribe((state) => {
  const { pathname, search } = state.location;
  if (!EXCLUDED_LAST_LOCATION_PATHS.includes(pathname)) {
    localStorage.setItem('lastLocation', `${pathname}${search}`);
  }
});

const App = () => {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        refetchOnWindowFocus: false,
        retry: false,
        enabled: true,
        gcTime: 0,
      },
    },
  });

  if (authType === 'internal' || authType === '') {
    return (
      <>
        <main>
          <MsalProvider instance={msalInstance}>
            <ConfigProvider
              theme={{
                token: {
                  // Seed Token
                  colorPrimary: '#004E42',
                  colorInfo: '#004E42',
                  colorInfoBg: '#e5e7eb',
                  colorLink: '#004E42',
                  fontFamily: 'Sora, sans-serif',
                  fontFamilyCode: 'Sora, sans-serif',
                  fontSize: 11,
                  colorLinkHover: '#004E42',
                },
                components: {
                  Tag: {
                    defaultBg: '#e5e7eb',
                    defaultColor: '#6b7280',
                  },
                  Button: {
                    primaryShadow: 'none',
                  },
                  Table: {
                    headerBg: '#D1E0D7',
                  },
                },
              }}
            >
              <QueryClientProvider client={queryClient}>
                <ClientProvider>
                  <UserPreferencesProvider>
                    <ScrollToTop />
                    <RouterProvider router={router} />
                  </UserPreferencesProvider>
                </ClientProvider>
                <ReactQueryDevtools initialIsOpen={false} />
              </QueryClientProvider>
            </ConfigProvider>
          </MsalProvider>
        </main>
      </>
    );
  }
  return (
    <>
      <main>
        <ConfigProvider
          theme={{
            token: {
              // Seed Token
              colorPrimary: '#004E42',
              colorInfo: '#004E42',
              colorInfoBg: '#e5e7eb',
              colorLink: '#004E42',
              fontFamily: 'Sora, sans-serif',
              fontSize: 11,
              colorLinkHover: '#004E42',
              colorIconHover: '#004E42',
            },
            components: {
              Tag: {
                defaultBg: '#e5e7eb',
                defaultColor: '#6b7280',
              },
              Button: {
                primaryShadow: 'none',
              },
            },
          }}
        >
          <QueryClientProvider client={queryClient}>
            <ClientProvider>
              <UserPreferencesProvider>
                <ScrollToTop />
                <RouterProvider router={router} />
              </UserPreferencesProvider>
            </ClientProvider>
            <ReactQueryDevtools initialIsOpen={false} />
          </QueryClientProvider>
        </ConfigProvider>
      </main>
    </>
  );
};

export default App;
