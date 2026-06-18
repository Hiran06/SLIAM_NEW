import { useQuery } from '@tanstack/react-query';

import ContractService from '../../../APIServices/ContractService';
import { MultiFilters } from '../../../utils/types';
import { generateSearchQuery } from '../../../utils/helpers';

export const useClientContracts = (
  page: number,
  pageSize: number,
  customerId: string,
  multipleFilters?: MultiFilters[] | null,
  sortBy?: string,
  sortOrder?: string
) => {
  let filters = '';
  filters = multipleFilters ? generateSearchQuery(multipleFilters) : '';

  return useQuery({
    queryKey: [
      'contracts',
      page,
      pageSize,
      filters,
      customerId,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      ContractService.getContracts(page, pageSize, filters, sortBy, sortOrder),
  });
};
