import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';

export const useMoveHistory = (
  assetId: string | undefined,
  page: number,
  pageSize: number
) => {
  return useQuery({
    queryKey: ['assetHistory', page, pageSize, assetId],
    queryFn: () =>
      AssetService.getAssetHistory(
        assetId!,
        page,
        pageSize,
        'locationUpdated=true'
      ),
  });
};
