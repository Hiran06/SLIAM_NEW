import { axiosPrivate } from '../api/axios';
import { generateSearchQuery } from '../utils/helpers';
import { MultiFilters } from '../utils/types';

// define the CustomerAssetType interface

export const getAllCustomerAssets = async (
  page: number,
  size: number,
  multipleFilters: MultiFilters[] | null,
  sortBy?: string,
  sortOrder?: string
) => {
  let filters = '';
  if (multipleFilters && multipleFilters.length > 0) {
    filters = generateSearchQuery(multipleFilters).slice(0, -1); // Remove the trailing '&'
  }
  return axiosPrivate({
    url: `/assets/customer-asset-list${filters ? `?${filters}` : ''}`,
    method: 'GET',
    params: {
      page,
      size,
      sortBy: sortBy || 'updatedAt',
      sortOrder: sortOrder || 'desc',
    },
  });
};
