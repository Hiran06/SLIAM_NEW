import { useQuery } from '@tanstack/react-query';

import CustomerService from '../../../APIServices/CustomerService';

export const useCustomers = (
  page: number,
  pageSize: number,
  filters?: string,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: ['customers', page, pageSize, filters, sortBy, sortOrder],
    queryFn: () =>
      CustomerService.getCustomers(page, pageSize, filters, sortBy, sortOrder),
  });
};
