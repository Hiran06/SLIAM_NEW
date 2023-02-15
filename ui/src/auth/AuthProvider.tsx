import React, { createContext, useMemo, useState } from 'react';

const AuthContext = createContext<any | null>(null);

type AuthProps = {
  children: React.ReactNode;
};

export const AuthProvider: React.FC<AuthProps> = ({
  children,
}): JSX.Element => {
  const [auth, setAuth] = useState({});

  const value = useMemo(() => {
    return { auth, setAuth };
  }, [auth]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export default AuthContext;
