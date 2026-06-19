import { useQuery } from '@tanstack/react-query';

import CustomerService from '../../../APIServices/CustomerService';
import { MultiFilters } from '../../../utils/types';

export const useCustomers = (
  page: number,
  pageSize: number,
  multipleFilters?: MultiFilters[] | null,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: ['customers', page, pageSize, multipleFilters, sortBy, sortOrder],
    queryFn: () =>
      CustomerService.getCustomers(
        page,
        pageSize,
        multipleFilters,
        sortBy,
        sortOrder
      ),
  });
};
