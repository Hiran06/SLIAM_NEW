/* eslint-disable no-useless-catch */
import { axiosPrivate } from '../api/axios';
import { ContractType } from '../models/ContractType';
import { ServiceType } from '../models/ServiceType';

/**
 * @remarks
 * Used for getting list of Contract.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getContracts = async (
  customerID?: string,
  params?: string,
  pageNum = 0,
  pageSize = 10
) => {
  if (!params) params = '';
  if (!customerID) customerID = '';
  try {
    const response = await axiosPrivate.get(`contracts${params}`, {});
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
    const response = await axiosPrivate.post(`contracts`, contract);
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
    const response = await axiosPrivate.get(`contracts/${contractID}`, {});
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
    const response = await axiosPrivate.delete(`contracts/${contractID}`, {});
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
    const response = await axiosPrivate.put(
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
    const response = await axiosPrivate.get(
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
    const response = await axiosPrivate.get(
      `contracts/${contractID}/services`,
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
    const response = await axiosPrivate.delete(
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
    const response = await axiosPrivate.put(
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
    const response = await axiosPrivate.put(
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
    const response = await axiosPrivate.post(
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
    const response = await axiosPrivate.get(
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
  deleteContractServiceById,
  acceptContract,
  rejectContract,
  createContractService,
  getAllContractsByCustomer,
};
