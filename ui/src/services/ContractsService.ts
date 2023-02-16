/* eslint-disable no-useless-catch */
import axios from '../API/axios';
import { ContractType } from '../models/ContractType';

/**
 * @remarks
 * Used for getting list of Contract.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getContracts = async () => {
  try {
    const response = await axios.get(`contracts`, {});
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
    const response = await axios.post(`contracts`, {
      contract,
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
const getContractByID = async (contractID: string) => {
  try {
    const response = await axios.get(`contracts/${contractID}`, {});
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
    const response = await axios.delete(`contracts/${contractID}`, {});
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
    const response = await axios.put(`contracts/${contractID}`, { contract });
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
};
