import { useQuery } from '@tanstack/react-query';

import CustomerMapService from '../../../APIServices/CustomerMapService';
import type { MultiFilters } from '../../../utils/types';

export const useCustomerMap = (
  page: number,
  pageSize: number,
  isdeleted: boolean,
  multipleFilters: MultiFilters[] | null,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: [
      'customer-map',
      page,
      pageSize,
      isdeleted,
      multipleFilters,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      CustomerMapService.getCustomerMap(
        page,
        pageSize,
        isdeleted,
        multipleFilters,
        sortBy,
        sortOrder
      ),
  });
};
