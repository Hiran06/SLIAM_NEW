import { useMsal } from '@azure/msal-react';
import { useNavigate } from 'react-router-dom';

const useLogout = () => {
  const navigate = useNavigate();
  // const { instance } = useMsal();

  const logout = async () => {
    if (localStorage.getItem('authType') === 'internal') {
      /* await instance.initialize();
      const accounts = instance.getAllAccounts();
      if (accounts.length > 0) {
        await instance.logoutRedirect({
          postLogoutRedirectUri: '/auth/internal?action=logout',
        });
      } */
      navigate('/auth/internal?action=logout', { replace: true });
    } else {
      navigate('/auth/external?action=logout', { replace: true });
    }
  };

  return logout;
};

export default useLogout;
