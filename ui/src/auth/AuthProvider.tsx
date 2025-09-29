import React, { createContext, useEffect, useMemo, useState } from 'react';

// TODO: move this to more appropriate place
export enum UserRole {
  admin = 'ncr-admin',
  client = 'ncr-client',
  ncrUser = 'ncr-user',
}

export enum CustomerRole {
  cadenceUser = 'cadence-user@r3ncrorg.onmicrosoft.com',
  valleyNationalBankUser = 'valleynationalbank-user@r3ncrorg.onmicrosoft.com',
  gecuUser = 'gecu-user@r3ncrorg.onmicrosoft.com',
  customer = 'ncr-customer@r3ncrorg.onmicrosoft.com',
  dollarbankUser = 'dollarbank-user@r3ncrorg.onmicrosoft.com',
  eslUser = 'esl-user@r3ncrorg.onmicrosoft.com',
  eastwestbankUser = 'eastwestbank-user@r3ncrorg.onmicrosoft.com',
  plainscapitalUser = 'plainscapital-user@r3ncrorg.onmicrosoft.com',
  santanderUser = 'santander-user@r3ncrorg.onmicrosoft.com',
  deltaUser = 'delta-user@r3ncrorg.onmicrosoft.com',
  becuUser = 'becu-user@r3ncrorg.onmicrosoft.com',
  arvestUser = 'arvest-user@r3ncrorg.onmicrosoft.com',
  empeopleUser = 'empeople-user@r3ncrorg.onmicrosoft.com',
  southcarolinaUser = 'southcarolina-user@r3ncrorg.onmicrosoft.com',
  demoUser = 'demo_user1@r3ncrorg.onmicrosoft.com',
}

type AuthContextType = {
  auth: any;
  setAuth: (value: any) => void;
};

const AuthContext = createContext<any | null>(null);
// eslint-disable-next-line @typescript-eslint/ban-ts-comment
// @ts-ignore next-line
export const AuthProvider: React.FC = ({ children }): JSX.Element => {
  const [auth, setAuth] = useState(() => {
    const savedAuth = localStorage.getItem('auth');
    return savedAuth ? JSON.parse(savedAuth) : null;
  });

  useEffect(() => {
    if (auth) {
      localStorage.setItem('auth', JSON.stringify(auth));
    } else {
      localStorage.removeItem('auth');
    }
  }, [auth]);

  const value = useMemo(() => {
    return { auth, setAuth };
  }, [auth]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export default AuthContext;
