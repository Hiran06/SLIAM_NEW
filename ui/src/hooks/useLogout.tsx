import { useNavigate } from 'react-router-dom';

import { removeSession } from '../utils/helpers';

const useLogout = () => {
  const navigate = useNavigate();
  // const { instance } = useMsal();

  const logout = async () => {
    // await instance.logoutPopup();
    if (localStorage.getItem('authEntry') === 'myncr-internal') {
      navigate('/auth/internal?action=logout', { replace: true });
      return;
    }
    if (localStorage.getItem('authEntry') === 'myncr-external') {
      navigate('/auth/external?action=logout', { replace: true });
      return;
    }

    removeSession();
    navigate('/?action=logout', { replace: true });
  };

  return logout;
};

export default useLogout;
