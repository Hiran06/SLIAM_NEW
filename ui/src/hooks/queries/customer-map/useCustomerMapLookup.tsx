import { useQuery } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';

export const useCustomerMapLookup = () => {
  return useQuery({
    queryKey: ['customer-map-lookup'],
    queryFn: () => CustomerMapService.getCustomerMapLookup(),
    staleTime: 0,
  });
};
