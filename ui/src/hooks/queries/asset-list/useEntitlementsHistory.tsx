import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';

export const useEntitlementsHistory = (
  assetId: string | undefined,
  page: number,
  pageSize: number,
  filters?: string
) => {
  return useQuery({
    queryKey: ['entitlementHistory', assetId, page, pageSize, filters],
    queryFn: () =>
      AssetService.getAssetHistory(assetId!, page, pageSize, filters),
  });
};
