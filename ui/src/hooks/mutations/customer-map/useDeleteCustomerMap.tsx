import { useMutation } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';

export const useDeleteCustomerMap = () => {
  return useMutation({
    mutationKey: ['customer-map-delete'],
    mutationFn: CustomerMapService.delete,
  });
};
