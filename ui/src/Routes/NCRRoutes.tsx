import React from 'react';

import { Outlet } from 'react-router-dom';

const NCRRoutes = () => {
  return (
    <div className="portal">
      <Outlet />
    </div>
  );
};

export default NCRRoutes;
