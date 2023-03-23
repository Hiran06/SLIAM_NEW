/* eslint-disable react-hooks/exhaustive-deps */
import React from 'react';
import {
  createContext,
  useContext,
  useEffect,
  useLayoutEffect,
  useState,
} from 'react';

// eslint-disable-next-line import/no-extraneous-dependencies
import { useKeycloak } from '@react-keycloak/web';
import { useLocation } from 'react-router-dom';

import UserService from '../APIServices/UserServices';
import { UserType } from '../models/UserType';

export type UserAccountContextType = {
  previousPath: string | undefined;
  user: UserType | any;
  setUser: (value: UserType | undefined) => void;
};
export const UserAccountContext = createContext<UserAccountContextType | any>(
  undefined
);

export const UserAccountProvider = ({ children }: any) => {
  const location = useLocation();
  const { keycloak } = useKeycloak();
  const isLoggedIn = keycloak.authenticated;

  const [currentPath, setCurrentPath] = useState<string>('');
  const [previousPath, setPreviousPath] = useState<string>('');
  const [user, setUser] = useState<UserType>();

  useEffect(() => {
    if (location.pathname !== currentPath) {
      setPreviousPath(currentPath);
      setCurrentPath(location.pathname);
      sessionStorage.setItem('PREVIOUS_LOCATION', currentPath);
    }
  }, [location.pathname, currentPath, isLoggedIn]);

  return (
    <UserAccountContext.Provider
      // eslint-disable-next-line react/jsx-no-constructed-context-values
      value={{
        user,
      }}
    >
      {children}
    </UserAccountContext.Provider>
  );
};

export const useUserAccount = () => {
  const context = useContext(UserAccountContext);
  if (context === undefined) {
    throw new Error('useUser must be used within a UserAccount Provider');
  }
  return context;
};
