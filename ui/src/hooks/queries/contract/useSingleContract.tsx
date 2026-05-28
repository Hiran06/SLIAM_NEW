import { useQuery } from '@tanstack/react-query';

import ContractService from '../../../APIServices/ContractService';

export const useSingleContract = (contractId: string) => {
  return useQuery({
    queryKey: ['singleContract', contractId],
    queryFn: () => ContractService.getContractById(contractId),
    enabled: !!contractId,
  });
};
