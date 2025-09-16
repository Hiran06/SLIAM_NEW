import { AxiosError } from 'axios';

import { axiosPrivate } from '../api/axios';
import { generateSearchQuery } from '../utils/helpers';
import {
  MultiFilters,
  serviceTagValidationType,
  siteNameValidationType,
  updateServiceTagType,
  updateSiteNameType,
} from '../utils/types';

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

export const getValidateServiceTag = async (
  assetId: string,
  serviceTag: string
): Promise<serviceTagValidationType> => {
  // http://localhost:8080/assets/servicetag/validate?assetId=e8b8903e-6e40-4d54-a3ec-62fe2a8ca5fc&updatedServiceTag=WA061146-1
  try {
    const response = await axiosPrivate({
      url: `/assets/servicetag/validate`,
      method: 'GET',
      params: {
        assetId,
        updatedServiceTag: serviceTag,
      },
    });
    return { status: response.status, message: response.data.message };
  } catch (error: AxiosError | any) {
    return {
      status: error?.response?.status,
      message: error?.response?.data.message,
    };
  }
};

export const updateServiceTag = async (body: updateServiceTagType) => {
  // http://localhost:8080/assets/servicetag/update
  return axiosPrivate.post('/assets/servicetag/update', body);
};

export const getValidateSiteName = async (
  assetId: string,
  updatedSiteName: string
): Promise<siteNameValidationType> => {
  // GET localhost:8080/assets/siteName/validate?assetId=fbb72324-80fb-4122-9029-882fd4089bbc&updatedSiteName=Peachtree City-2
  try {
    const response = await axiosPrivate({
      url: `/assets/siteName/validate`,
      method: 'GET',
      params: {
        assetId,
        updatedSiteName,
      },
    });
    return { status: response.status, message: response.data.message };
  } catch (error: AxiosError | any) {
    return {
      status: error?.response?.status,
      message: error?.response?.data.message,
    };
  }
};

export const updateSiteName = async (body: updateSiteNameType) => {
  // localhost:8080/assets/siteName/update
  return axiosPrivate.post('/assets/siteName/update', body);
};
