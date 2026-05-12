import { useMutation } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';

export const useUpdateCustomerMap = () => {
  return useMutation({
    mutationKey: ['customer-map-update'],
    mutationFn: CustomerMapService.update,
  });
};
