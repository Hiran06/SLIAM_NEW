import { useMsal } from '@azure/msal-react';
import { useNavigate } from 'react-router-dom';

import useAuth from './useAuth';

const useLogout = () => {
  const authData = useAuth();
  const { setAuth } = authData || {}; // Handle null authData
  const navigate = useNavigate();
  const { instance: msalInstance } = useMsal(); // Handle null authData

  const logout = async () => {
    await msalInstance.initialize();
    const accounts = msalInstance.getAllAccounts();
    if (accounts.length > 0) {
      msalInstance.logoutRedirect({
        account: accounts[0],
      });
    }
    setAuth({});
    sessionStorage.removeItem('refreshToken');
    sessionStorage.removeItem('accessToken');
    sessionStorage.removeItem('customer');
    sessionStorage.removeItem('user');
  };

  return logout;
};

export default useLogout;
