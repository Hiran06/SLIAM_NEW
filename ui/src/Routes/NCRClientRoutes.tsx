import React from 'react';

import { useKeycloak } from '@react-keycloak/web';
import { Outlet } from 'react-router-dom';

import NotFoundPage from '../components/NotFoundPage/NotFoundPage';
import { useUserAccount } from '../Context/UserContextProvider';

const NCRClientRoutes = () => {
  const { keycloak } = useKeycloak();
  const isLoggedIn = keycloak.authenticated;
  const { isAdmin } = useUserAccount();

  return isLoggedIn && isAdmin ? (
    <div className="portal 1">
      <Outlet />
    </div>
  ) : (
    <>
      <h1>this</h1>
      {/* <NotFoundPage /> */}
    </>
  );
};

export default NCRClientRoutes;
