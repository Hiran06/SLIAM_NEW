import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';

export const useAssetServiceMapping = (
  assetClass: string,
  customerNbr: string,
  productId: string,
  enabled: boolean
) => {
  return useQuery({
    queryKey: ['serviceMapping', customerNbr, assetClass, productId],
    queryFn: () =>
      AssetService.getAssetServiceMapping(assetClass, customerNbr, productId),
    retryOnMount: true,
    staleTime: 0,
    throwOnError: true,
    enabled: enabled && !!customerNbr && !!assetClass && !!productId,
  });
};
