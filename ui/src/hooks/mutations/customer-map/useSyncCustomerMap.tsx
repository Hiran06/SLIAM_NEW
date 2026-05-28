import { useMutation } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';

export const useSyncCustomerMap = () => {
  return useMutation({
    mutationKey: ['customer-map-sync'],
    mutationFn: () => CustomerMapService.postAutomationRule(),
  });
};
