import { useQuery } from '@tanstack/react-query';

import UserServices from '../../../APIServices/UserServices';

export const useUserInfo = (accessToken: string | null) => {
  return useQuery({
    queryKey: ['userInfo', accessToken],
    queryFn: () => UserServices.getUser(accessToken || ''),
    enabled: !!accessToken,
  });
};
