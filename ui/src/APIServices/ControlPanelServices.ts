import { AxiosResponse } from 'axios';

import { axiosPrivate } from '../api/axios';
import { type ControlPanelServiceTagType } from '../models/ControlPanelServiceTagType';
import ControlPanelSiteName from '../models/ControlPanelSiteNameType';
import { generateSearchQuery } from '../utils/helpers';
import { MultiFilters, StatusCountsType } from '../utils/types';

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
    filters = generateSearchQuery(multipleFilters); // Remove the trailing '&'
  }

  if (statusFilter === 'RecentlyUpdated') {
    filters +=
      filters.length > 0 ? `&recentlyUpdated=true` : `recentlyUpdated=true`;
  } else if (statusFilter) {
    filters +=
      filters.length > 0 ? `&status=${statusFilter}` : `status=${statusFilter}`;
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

export const getServiceTagStatusCount = async (): Promise<
  AxiosResponse<StatusCountsType>
> => {
  return axiosPrivate({
    url: '/assets/control-panel/status-counts?updateType=servicetag',
    method: 'GET',
  });
};

export const getAllSiteNameRows = async (
  page: number,
  size: number,
  multipleFilters: MultiFilters[] | null,
  statusFilter: string,
  sortBy?: string,
  sortOrder?: string
): Promise<AxiosResponse<ControlPanelSiteName[]>> => {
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
    url: `/assets/siteName/control-panel${filters ? `?${filters}` : ''}`,
    method: 'GET',
    params: {
      page,
      size,
      sortBy: sortBy || 'updateRequestTimestamp',
      sortOrder: sortOrder || 'desc',
    },
  });
};

export const getSiteNameStatusCount = async (): Promise<
  AxiosResponse<StatusCountsType>
> => {
  return axiosPrivate({
    url: '/assets/control-panel/status-counts?updateType=sitename',
    method: 'GET',
  });
};
