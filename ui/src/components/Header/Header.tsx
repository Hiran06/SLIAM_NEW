import React from 'react';

import NCR from '../../assets/images/NCR_logo_without_background.png';

import './Header.scss';

const Header = () => {
  return (
    <div>
      <header className="shadow">
        <div className="mx-auto py-2 px-5 sm:px-6 lg:px-8 flex">
          <img
            className="h-6 w-20 mr-6 mt-0.5"
            src={NCR}
            alt="NCR-Logo-Transparent"
          />

          <h1 className="text-xl font-bold tracking-tight text-gray-900">
            Shared Ledger
          </h1>
        </div>
      </header>
    </div>
  );
};
export default Header;
