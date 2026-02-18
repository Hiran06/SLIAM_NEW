import z from 'zod/v4';

import type { LogsResponse, MultiFilters } from './types';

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
  if (searchQuery.endsWith('&')) {
    searchQuery = searchQuery.slice(0, -1);
  }
  return searchQuery;
};

export const checkSearchKeyExists = (
  searchKey: string,
  multipleFilters: MultiFilters[]
) => {
  return (
    multipleFilters &&
    multipleFilters.some((element) => {
      if (searchKey === 'productId' && element.searchKey === 'hasProductId')
        return true;
      if (searchKey === 'serviceTag' && element.searchKey === 'hasServiceTag')
        return true;
      if (element.searchKey === searchKey) return true;
    })
  );
};

export const isEmpty = <T extends object>(obj: T) => {
  return Object.keys(obj).length === 0;
};

export const setValidationErrors = <T extends z.ZodObject, U extends object>(
  zodValidationRules: T,
  formObjectValues: U
) => {
  const validationResult = zodValidationRules.safeParse(formObjectValues);
  const invalidFields: { [key: string]: string } = {};
  if (!validationResult.success && validationResult.error) {
    const { properties } = z.treeifyError(validationResult.error);
    if (properties) {
      Object.keys(properties).forEach((key) => {
        const error = properties[key as keyof typeof properties];
        if (error && 'errors' in error && Array.isArray(error.errors)) {
          invalidFields[key] = error.errors.join(', ');
        }
        if (error && 'properties' in error && error.properties) {
          // Handle nested properties
          Object.keys(error.properties).forEach((nestedKey) => {
            const nestedError =
              error.properties &&
              error.properties[nestedKey as keyof typeof error.properties];
            if (
              nestedError &&
              typeof nestedError === 'object' &&
              nestedError !== null &&
              'errors' in nestedError &&
              Array.isArray(nestedError.errors)
            ) {
              invalidFields[`${key}.${nestedKey}`] =
                nestedError.errors.join(', ');
            }
          });
        }
      });
    }
  }
  return invalidFields;
};

export const setMsalProviderConfig = (authType: string) => {
  localStorage.setItem('authType', authType);
  window.location.reload();
};

export const generateRandomString = (length: number): string => {
  const array = new Uint8Array(length);
  crypto.getRandomValues(array);
  return Array.from(array, (dec) => `0${dec.toString(16)}`.slice(-2)).join('');
};

export const encodeStringSha256 = async (
  input: string
): Promise<ArrayBuffer> => {
  const encoder = new TextEncoder();
  const data = encoder.encode(input);
  return crypto.subtle.digest('SHA-256', data);
};

export const encodeStringBase64Url = (input: ArrayBuffer): string => {
  const base64 = btoa(String.fromCharCode(...new Uint8Array(input)));
  return base64.replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '');
};

export const generatePkceCodes = async () => {
  const codeVerifier = generateRandomString(64);
  const hash = await encodeStringSha256(codeVerifier);
  const codeChallenge = encodeStringBase64Url(hash);
  localStorage.setItem('pkce_code_verifier', codeVerifier);
  return codeChallenge;
};

export const generateLoginURL = async (path: string) => {
  const codeChallenge = await generatePkceCodes();
  const urlQueryParams = new URLSearchParams({
    response_type: 'code',
    client_id: import.meta.env.VITE_APP_AZUREAD_B2C_CLIENTID,
    /* redirect_uri: path
      ? import.meta.env.VITE_APP_AZUREAD_B2C_REDIRECT_URL
      : import.meta.env.VITE_APP_AZUREAD_REDIRECT_URL, */
    redirect_uri: import.meta.env.VITE_APP_AZUREAD_B2C_REDIRECT_URL,
    scope: 'openid offline_access profile',
    code_challenge: codeChallenge,
    code_challenge_method: 'S256',
  });
  return `${
    import.meta.env.VITE_APP_AZUREAD_B2C_AUTHORITY
  }/oauth2/v2.0/authorize?${urlQueryParams.toString()}`;
};

export const removeSession = async () => {
  localStorage.removeItem('refreshToken');
  localStorage.removeItem('accessToken');
  localStorage.removeItem('customer');
  localStorage.removeItem('user');
  localStorage.removeItem('userPreferences_pageSize');
  localStorage.removeItem('customerAssetExportLogId');
  localStorage.removeItem('pkce_code_verifier');
  localStorage.removeItem('auth');
  localStorage.removeItem('authType');
  localStorage.removeItem('authEntry');
};

export const formatAddressString = (
  addressLine1: string,
  addressLine2: string,
  city: string,
  state: string
): string => {
  let address = '';
  if (addressLine1) {
    address += `${addressLine1},`;
  }
  if (addressLine2) {
    address += `${addressLine2},`;
  }
  if (city) {
    address += `${city},`;
  }

  return `${address}${state}`;
};
