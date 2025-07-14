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

  // eslint-disable-next-line no-nested-ternary
  return auth?.roles?.find((role: string) => allowedRoles?.includes(role)) ? (
    <>{children}</>
  ) : auth?.accessToken ? (
    <Navigate to="/unauthorized" state={{ from: locationState }} replace />
  ) : (
    <Navigate to="/" state={{ from: locationState }} replace />
  );
};

export default RequireAuth;
