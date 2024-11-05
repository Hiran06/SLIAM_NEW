import React from 'react';

import './Footer.scss';
import Corda from '../../assets/images/corda.png';

const Footer = () => {
  return (
    <footer className="mt-auto">
      <div className="footer-container">
        <p className="text-l font-bold tracking-tight text-ncr-brand-gray-900 ">
          © R3 {new Date().getFullYear()}
        </p>
        <p className="text-l font-bold tracking-tight text-ncr-brand-gray-700">
          powered by
        </p>
        <img
          className="h-7 w-7 mr-4 -mt-3 ml-4"
          src={Corda}
          alt="Corda-Logo-Transparent"
        />
      </div>
    </footer>
  );
};

export default Footer;
