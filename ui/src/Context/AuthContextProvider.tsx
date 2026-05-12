import { createContext, useContext } from 'react';

export type AuthContextType = {
  userIsAuthenticated: boolean | null;
  setUserIsAuthenticated: (value: boolean | null) => void;
};

export const AuthContext = createContext<AuthContextType>({
  userIsAuthenticated: null,
  setUserIsAuthenticated: (value) => void 0,
});

export const useAuth = () => useContext(AuthContext);
