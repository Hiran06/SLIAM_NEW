import React from 'react';

import { Outlet } from 'react-router-dom';

const NCRRoutes = () => {
  return (
    <div className="portal ncr">
      <Outlet />
    </div>
  );
};

export default NCRRoutes;
