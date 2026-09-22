import { useQuery } from '@tanstack/react-query';

import AssetService from '../../../APIServices/AssetService';
import { MultiFilters } from '../../../utils/types';

export const useAssets = (
  page: number,
  pageSize: number,
  multipleFilters?: MultiFilters[] | string | null,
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
      multipleFilters,
      customerId,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      AssetService.getAssets(
        page,
        pageSize,
        multipleFilters,
        customerId,
        isCustomer,
        sortBy,
        sortOrder
      ),
  });
};
