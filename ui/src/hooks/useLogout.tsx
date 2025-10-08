import { useMsal } from '@azure/msal-react';
import { useNavigate } from 'react-router-dom';

import useAuth from './useAuth';

const useLogout = () => {
  const authData = useAuth();
  const { setAuth } = authData || {};
  const navigate = useNavigate();
  const { instance: msalInstance } = useMsal();

  const logout = async () => {
    // Clear all local state first
    if (setAuth) setAuth({});
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('accessToken');
    localStorage.removeItem('customer');
    localStorage.removeItem('user');
    localStorage.removeItem('auth');
    localStorage.removeItem('userPreferences_pageSize');
    localStorage.removeItem('customerAssetExportLogId');
    localStorage.removeItem('pkce_code_verifier');

    // Use navigate to redirect to login page
    navigate('/', { replace: true });

    // Then handle MSAL logout
    if (localStorage.getItem('authType') === 'internal') {
      await msalInstance.initialize();
      const accounts = msalInstance.getAllAccounts();
      if (accounts.length > 0) {
        msalInstance.logoutRedirect({
          account: accounts[0],
        });
      }
    }
    localStorage.removeItem('authType');
  };

  return logout;
};

export default useLogout;
