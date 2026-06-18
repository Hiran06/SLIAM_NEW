import { useQuery } from '@tanstack/react-query';

import ContractService from '../../../APIServices/ContractService';
import { MultiFilters } from '../../../utils/types';

export const useContracts = (
  page: number,
  pageSize: number,
  multipleFilters?: MultiFilters[] | null,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: ['contracts', page, pageSize, multipleFilters, sortBy, sortOrder],
    queryFn: () =>
      ContractService.getContracts(
        page,
        pageSize,
        multipleFilters,
        sortBy,
        sortOrder
      ),
  });
};
