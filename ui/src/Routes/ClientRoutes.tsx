import React from 'react';

import { Outlet } from 'react-router-dom';

const ClientRoutes = () => {
  return (
    <div className="portal">
      <Outlet />
    </div>
  );
};

export default ClientRoutes;
