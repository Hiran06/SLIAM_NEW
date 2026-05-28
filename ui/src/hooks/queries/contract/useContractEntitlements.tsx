import { useQuery } from '@tanstack/react-query';

import ContractService from '../../../APIServices/ContractService';

export const useContractEntitlements = (
  contractId: string,
  page: number,
  pageSize: number,
  filters?: string
) => {
  return useQuery({
    queryKey: ['currentEntitlements', contractId, page, pageSize, filters],
    queryFn: () =>
      ContractService.getContractHistory(contractId, page, pageSize, filters),
  });
};
