import { useQuery } from '@tanstack/react-query';

import ContractService from '../../../APIServices/ContractService';

export const useClientContracts = (
  page: number,
  pageSize: number,
  customerId: string,
  filters?: string,
  sortBy?: string,
  sortOrder?: string
) => {
  const combinedFilters = `customerId=${customerId}${
    filters ? `&${filters}` : ''
  }`;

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
      ContractService.getContracts(
        page,
        pageSize,
        combinedFilters,
        sortBy,
        sortOrder
      ),
  });
};
