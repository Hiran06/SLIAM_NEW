import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';

export const useAssets = (
  page: number,
  pageSize: number,
  filters?: string,
  customerId?: string,
  isCustomer?: boolean,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: [
      'assets',
      page,
      pageSize,
      filters,
      customerId,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      AssetService.getAssets(
        page,
        pageSize,
        filters,
        customerId,
        isCustomer,
        sortBy,
        sortOrder
      ),
  });
};
