import { useQuery } from '@tanstack/react-query';

import { getServiceTagStatusCount } from '../../../APIServices/ControlPanelServices';

export const useServiceTagStatusCount = () => {
  return useQuery({
    queryKey: ['service-tag-status-count'],
    queryFn: async () => getServiceTagStatusCount(),
  });
};
