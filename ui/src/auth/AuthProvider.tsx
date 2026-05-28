import React, { createContext, useEffect, useMemo, useState } from 'react';

// TODO: move this to more appropriate place
export enum UserRole {
  admin = 'ncr-admin',
  client = 'ncr-client',
  ncrUser = 'ncr-user',
}

const AuthContext = createContext<any | null>(null);

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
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
