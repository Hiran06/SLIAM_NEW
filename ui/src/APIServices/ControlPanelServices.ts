import { AxiosResponse } from 'axios';

import { axiosPrivate } from '../api/axios';
import { type ControlPanelServiceTagType } from '../models/ControlPanelServiceTagType';
import { generateSearchQuery } from '../utils/helpers';
import { MultiFilters } from '../utils/types';

// define the CustomerAssetType interface

export const getAllServiceTagRows = async (
  page: number,
  size: number,
  multipleFilters: MultiFilters[] | null,
  statusFilter: string,
  sortBy?: string,
  sortOrder?: string
): Promise<AxiosResponse<ControlPanelServiceTagType[]>> => {
  let filters = '';
  if (multipleFilters && multipleFilters.length > 0) {
    filters = generateSearchQuery(multipleFilters).slice(0, -1); // Remove the trailing '&'
  }

  if (statusFilter === 'RecentlyUpdated') {
    filters += `&recentlyUpdated=true`;
  } else {
    filters += `&status=${statusFilter}`;
  }

  return axiosPrivate({
    url: `/assets/servicetag/control-panel${filters ? `?${filters}` : ''}`,
    method: 'GET',
    params: {
      page,
      size,
      sortBy: sortBy || 'updateRequestTimestamp',
      sortOrder: sortOrder || 'desc',
    },
  });
};
