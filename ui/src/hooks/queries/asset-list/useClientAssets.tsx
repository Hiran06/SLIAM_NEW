import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';

export const useClientAssets = (
  page: number,
  size: number,
  filters?: string,
  tableFilter?: string,
  customerId?: string
) => {
  return useQuery({
    queryKey: ['clientAssets', page, size, filters, tableFilter, customerId],
    queryFn: () =>
      AssetService.getAssets(
        page,
        size,
        filters || tableFilter,
        customerId,
        true
      ),
  });
};
