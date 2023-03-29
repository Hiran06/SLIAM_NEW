/* eslint-disable no-useless-catch */
import { axiosDefault } from '../api/axios';
import { ContractType } from '../models/ContractType';
import { ServiceType } from '../models/ServiceType';

/**
 * @remarks
 * Used for getting list of Contract.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getContracts = async (params?: string) => {
  if (!params) params = '';

  try {
    const response = await axiosDefault.get(`contracts${params}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for creating a new Contract.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const createNewContract = async (contract: ContractType) => {
  try {
    const response = await axiosDefault.post(`contracts`, contract);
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
const getContractByID = async (contractID: string) => {
  try {
    const response = await axiosDefault.get(`contracts/${contractID}`, {});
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
const deleteContract = async (contractID: string) => {
  try {
    const response = await axiosDefault.delete(`contracts/${contractID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for updating a selected Contract.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const updateContract = async (contractID: string, contract: ContractType) => {
  try {
    const response = await axiosDefault.put(
      `contracts/${contractID}`,
      contract
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const getContractServiceByID = async (contractID: string) => {
  try {
    const response = await axiosDefault.get(
      `contracts/services/${contractID}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const getAllActiveContractServices = async (contractID: string) => {
  try {
    const response = await axiosDefault.get(
      `contracts/${contractID}/services`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const getAllActiveContractAssets = async (contractID: string) => {
  try {
    const response = await axiosDefault.get(
      `contracts/${contractID}/assets`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const deleteContractServiceById = async (
  contractID: string,
  serviceID: string
) => {
  try {
    const response = await axiosDefault.delete(
      `contracts/${contractID}/services/${serviceID}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const acceptContract = async (contractID: string) => {
  try {
    const response = await axiosDefault.put(
      `contracts/${contractID}/accept`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const rejectContract = async (contractID: string) => {
  try {
    const response = await axiosDefault.put(
      `contracts/${contractID}/reject`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const createContractService = async (
  contractID: string,
  service: ServiceType
) => {
  try {
    const response = await axiosDefault.post(
      `contracts/${contractID}/services`,
      service
    );
    return response;
  } catch (error) {
    throw error;
  }
};

const getAllContractsByCustomer = async (customerID: string) => {
  try {
    const response = await axiosDefault.get(
      `contracts?customerId=${customerID}`
    );
    return response;
  } catch (error) {
    throw error;
  }
};

export default {
  getContracts,
  createNewContract,
  getContractByID,
  deleteContract,
  updateContract,
  getContractServiceByID,
  getAllActiveContractServices,
  getAllActiveContractAssets,
  deleteContractServiceById,
  acceptContract,
  rejectContract,
  createContractService,
  getAllContractsByCustomer,
};
