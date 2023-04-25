import React, { createContext, useMemo, useState } from 'react';

// TODO: move this to more appropriate place
export enum UserRole {
  admin = 'ncr-admin',
  client = 'ncr-client',
}

const AuthContext = createContext<any | null>(null);
// eslint-disable-next-line @typescript-eslint/ban-ts-comment
// @ts-ignore next-line
export const AuthProvider: React.FC = ({ children }): JSX.Element => {
  const [auth, setAuth] = useState({});

  const value = useMemo(() => {
    return { auth, setAuth };
  }, [auth]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export default AuthContext;
