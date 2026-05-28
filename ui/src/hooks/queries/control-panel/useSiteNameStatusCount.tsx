import { useQuery } from '@tanstack/react-query';

import { getSiteNameStatusCount } from '../../../APIServices/ControlPanelServices';

export const useSiteNameStatusCount = () => {
  return useQuery({
    queryKey: ['site-name-status-count'],
    queryFn: async () => getSiteNameStatusCount(),
  });
};
