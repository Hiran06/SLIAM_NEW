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
    localStorage.removeItem('userPreferences_pageSize');
    localStorage.removeItem('customerAssetExportLogId');
    localStorage.removeItem('pkce_code_verifier');

    // Use navigate to redirect to login page
    if (localStorage.getItem('authType') === 'internal') {
      await msalInstance.initialize();
      const accounts = msalInstance.getAllAccounts();
      localStorage.removeItem('authType');
      localStorage.removeItem('auth');
      if (accounts.length > 0) {
        await msalInstance.logoutRedirect({
          postLogoutRedirectUri: '/auth/internal?action=logout',
        });
      }
    } else {
      navigate('/auth/external', { replace: true });
    }
  };

  return logout;
};

export default useLogout;
