/* eslint-disable no-useless-catch */
import { axiosDefault } from '../api/axios';
import { AssetType } from '../models/AssetType';

/**
 * @remarks
 * Used for getting list of Assets.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getAssets = async () => {
  try {
    const response = await axiosDefault.get(`assets`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for creating a new Asset.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const createNewAsset = async (asset: AssetType) => {
  try {
    const response = await axiosDefault.post(`assets`, {
      ...asset,
      contract: null,
    });
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for getting singular Asset.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getAssetByID = async (assetID: string) => {
  try {
    const response = await axiosDefault.get(`assets/${assetID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for deleting a selected Assets.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const deleteAsset = async (assetID: string) => {
  try {
    const response = await axiosDefault.delete(`assets/${assetID}`);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for updating a selected Asset.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const updateAsset = async (assetID: string, asset: AssetType) => {
  try {
    const response = await axiosDefault.put(`assets/${assetID}`, asset);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for getting all assets by contract id.
 *
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const getAssetsByContractID = async (contractID: string) => {
  try {
    const response = await axiosDefault.get(
      `/assets/findByContract?contract=${contractID}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const getAssetByCustomerID = async (customerID: string) => {
  try {
    const response = await axiosDefault.get(
      `/assets/findByCustomer?customerId=${customerID}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for accept asset.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const acceptAsset = async (assetID: string) => {
  try {
    const response = await axiosDefault.put(`assets/${assetID}/accept`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for reject asset.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const rejectAsset = async (assetID: string) => {
  try {
    const response = await axiosDefault.put(`assets/${assetID}/reject`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

const getAssetsByStatus = async (status: string, customerID?: string) => {
  try {
    const response = await axiosDefault.get(
      `assets/findByStatus?status=${status}`,
      {
        params: { customerId: customerID },
      }
    );
    return response;
  } catch (error) {
    throw error;
  }
};

export default {
  getAssetsByContractID,
  getAssets,
  createNewAsset,
  getAssetsByStatus,
  getAssetByID,
  deleteAsset,
  updateAsset,
  getAssetByCustomerID,
  acceptAsset,
  rejectAsset,
};
