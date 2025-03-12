import type { LogsResponse } from './types';

export const sliamUploaderFileType = (fileType: string) => {
  if (fileType === 'service_contract') {
    return 'Service Contract';
  }
  if (fileType === 'asset_ib_extract') {
    return 'Asset IB Extract';
  }
  if (fileType === 'asset_geotag_scan') {
    return 'Asset GeoTag Scan';
  }
  if (fileType === 'customer_site') {
    return 'Customer Site';
  }
  if (fileType === 'AssetClassServiceMap') {
    return 'Asset Class Service Map';
  }
  if (fileType === 'auto_rule_job') {
    return 'Auto Rule Job';
  }
  return fileType;
};

export const lastUploadedFileSummary = (
  fileType: string,
  fileLogs: LogsResponse[]
) => {
  if (fileLogs && fileLogs.length === 0) {
    return { summaryFile: '', uploadedAt: '' };
  }
  const file = fileLogs?.find((fl) => fl.fileType === fileType);
  return {
    summaryFile: file?.summaryFile,
    uploadedAt: file?.uploadedAt,
    progressStatus: file?.progressStatus,
  };
};

export const fileDownloadErrorCodes = (errorCode: number) => {
  if (errorCode === 2005) {
    return 'File location not found';
  }

  if (errorCode === 2004) {
    return 'File does not exist in the system';
  }

  return 'File download failed';
};

export const generateSearchQuery = (searchFields: any) => {
  // eslint-disable-next-line prefer-const
  let searchQuery = '';
  searchFields.forEach(
    (element: { searchKey: string; searchValue: string }) => {
      const encodedValue = encodeURIComponent(element.searchValue.trim());
      searchQuery = `${searchQuery}${element.searchKey}=${encodedValue}&`;
    }
  );
  return searchQuery;
};

export const checkSearchKeyExists = (
  searchKey: string,
  multipleFilters: any
) => {
  return (
    multipleFilters &&
    multipleFilters.some(
      (element: { searchKey: string; searchValue: string }) =>
        element.searchKey === searchKey
    )
  );
};

export const isEmpty = <T extends object>(obj: T) => {
  return Object.keys(obj).length === 0;
};
