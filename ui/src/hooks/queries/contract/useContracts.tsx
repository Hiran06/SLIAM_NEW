import { useQuery } from '@tanstack/react-query';

import ContractService from '../../../APIServices/ContractService';

export const useContracts = (
  page: number,
  pageSize: number,
  filters?: string,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: ['contracts', page, pageSize, filters, sortBy, sortOrder],
    queryFn: () =>
      ContractService.getContracts(page, pageSize, filters, sortBy, sortOrder),
  });
};
