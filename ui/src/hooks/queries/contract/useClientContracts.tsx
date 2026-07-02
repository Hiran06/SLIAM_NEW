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
  return useQuery({
    queryKey: [
      'contracts',
      page,
      pageSize,
      multipleFilters,
      sortBy,
      sortOrder,
      customerId,
    ],
    queryFn: () =>
      ContractService.getContracts(
        page,
        pageSize,
        multipleFilters,
        sortBy,
        sortOrder,
        customerId
      ),
  });
};
