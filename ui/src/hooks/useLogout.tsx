import Cookies from 'js-cookie';
import { useNavigate } from 'react-router-dom';

import useAuth from './useAuth';

const useLogout = () => {
  const { setAuth } = useAuth();
  const navigate = useNavigate();

  const logout = async () => {
    setAuth({});
    Cookies.remove('refreshToken');
    // navigate('/login');
  };

  return logout;
};

export default useLogout;
