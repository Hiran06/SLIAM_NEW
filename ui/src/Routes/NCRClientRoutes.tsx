import React from 'react';

import { Outlet } from 'react-router-dom';

import NotFoundPage from '../components/NotFoundPage/NotFoundPage';
import { useUserAccount } from '../Context/UserContextProvider';

const NCRClientRoutes = () => {
  const { isAdmin } = useUserAccount();

  return isAdmin ? (
    <div className="portal">
      <Outlet />
    </div>
  ) : (
    <>
      <NotFoundPage />
    </>
  );
};

export default NCRClientRoutes;
