/* eslint-disable no-useless-catch */
import { axiosDefault } from '../api/axios';
import { SiteType } from '../models/SiteType';

/**
 * @remarks
 * Used for getting list of Sites.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getSites = async (
  customerID?: string,
  params?: string,
  pageNum = 0,
  pageSize = 10
) => {
  if (!params) params = '';
  if (!customerID) customerID = '';
  try {
    const response = await axiosDefault.get(
      `sites?${customerID}&page=${pageNum}&size=${pageSize}${params}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for getting Site by ID.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const getSiteByID = async (siteID: string) => {
  try {
    const response = await axiosDefault.get(`sites/${siteID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for delete Site by ID.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const deleteSiteByID = async (siteID: string) => {
  try {
    const response = await axiosDefault.delete(`sites/${siteID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for get all Sites by ID.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const getAllSitesByCustomerID = async (
  customerID?: string,
  params?: string,
  pageNum = 0,
  pageSize = 10
) => {
  if (!params) params = '';
  try {
    const response = await axiosDefault.get(
      `sites/findByCustomer?customer=${customerID}&page=${pageNum}&size=${pageSize}${params}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for create Site.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const createNewSite = async (siteID: string, site: SiteType) => {
  try {
    const response = await axiosDefault.put(`sites/${siteID}`, site);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for update Site.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const updateSite = async (siteID: string, site: SiteType) => {
  try {
    const response = await axiosDefault.put(`sites/${siteID}`, site);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for accepting new Site.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const acceptSite = async (siteID: SiteType) => {
  try {
    const response = await axiosDefault.put(`sites/${siteID}/accept`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for reject Site.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const rejectSite = async (siteID: SiteType) => {
  try {
    const response = await axiosDefault.put(`sites/${siteID}/reject`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

export default {
  getSites,
  getSiteByID,
  deleteSiteByID,
  getAllSitesByCustomerID,
  createNewSite,
  updateSite,
  acceptSite,
  rejectSite,
};
