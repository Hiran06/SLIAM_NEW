import React from 'react';

import { Outlet } from 'react-router-dom';

const NCRClientRoutes = () => {
  return (
    <div className="portal">
      <Outlet />
    </div>
  );
};

export default NCRClientRoutes;
