import React from 'react';

import { useQuery } from '@tanstack/react-query';

import { getAllCustomerAssets } from '../../../APIServices/CustomerAssetService';
import { MultiFilters } from '../../../utils/types';

export const useGetAllAssets = (
  page?: number,
  size?: number,
  multipleFilters?: MultiFilters[] | null,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: [
      'customer-asset-list',
      page,
      size,
      multipleFilters,
      sortBy,
      sortOrder,
    ],
    queryFn: async () =>
      getAllCustomerAssets(
        page || 0,
        size || 10,
        multipleFilters as MultiFilters[] | null,
        sortBy,
        sortOrder
      ),
  });
};
