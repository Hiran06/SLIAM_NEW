/* eslint-disable no-useless-catch */
import axios from '../api/axios';

/**
 * @remarks
 * Used for upload CSV file.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const uploadCSV = async (csvRoute: string, file: any) => {
  try {
    const response = await axios.post(`/impex/import/${csvRoute}`, file);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used showing uploads.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const getUploadList = async () => {
  try {
    const response = await axios.get('/impex/import/logs?page=0&size=50');
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used to download ingested source data file of import Job
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const downloadIngestedSourceData = async (jobId: string) => {
  try {
    const response = await axios.get(`/impex/import/logs/${jobId}/srcfile`);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used to download execution summary file of import Job
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */

const downloadExecutionSummary = async (jobId: string) => {
  try {
    const response = await axios.get(`/impex/import/logs/${jobId}/summaryfile`);
    return response;
  } catch (error) {
    throw error;
  }
};

export default {
  uploadCSV,
  getUploadList,
  downloadIngestedSourceData,
  downloadExecutionSummary,
};
