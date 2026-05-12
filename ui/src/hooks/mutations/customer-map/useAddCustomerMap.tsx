import { useMutation } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';

export const useAddCustomerMap = () => {
  return useMutation({
    mutationKey: ['customer-map-add'],
    mutationFn: CustomerMapService.add,
  });
};
