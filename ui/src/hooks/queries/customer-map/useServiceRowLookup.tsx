import { useQuery } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';

export const useServiceRowLookup = (serviceNbr: string | undefined) => {
  return useQuery({
    queryKey: ['service-row-lookup', serviceNbr],
    queryFn: () => CustomerMapService.getServiceMapByServiceNbr(serviceNbr),
    enabled: !!serviceNbr,
  });
};
