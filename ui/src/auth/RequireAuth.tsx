import React from 'react';

import { Navigate } from 'react-router-dom';

import useAuth from '../hooks/useAuth';

const RequireAuth = ({ allowedRoles, children }: any) => {
  const { auth } = useAuth();
  const { location } = window;

  // Create a serializable location object with only the properties we need
  const locationState = {
    pathname: location.pathname,
    search: location.search,
    hash: location.hash,
  };
  if (auth?.roles?.find((role: string) => allowedRoles?.includes(role))) {
    return <>{children}</>;
  }

  if (auth?.accessToken) {
    return (
      <Navigate to="/unauthorized" state={{ from: locationState }} replace />
    );
  }

  if (!auth) {
    if (localStorage.getItem('authEntry') === 'myncr-internal') {
      return (
        <Navigate to="/auth/internal" state={{ from: locationState }} replace />
      );
    }
    if (localStorage.getItem('authEntry') === 'myncr-external') {
      return (
        <Navigate to="/auth/external" state={{ from: locationState }} replace />
      );
    }
    return <Navigate to="/" state={{ from: locationState }} replace />;
  }
};

export default RequireAuth;
