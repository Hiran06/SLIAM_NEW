import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';

export const useSingleAsset = (assetId: string) => {
  return useQuery({
    queryKey: ['singleAsset', assetId],
    queryFn: () => AssetService.getAssetById(assetId),
    staleTime: 0,
  });
};
