import React from 'react';

import { useQuery } from '@tanstack/react-query';

import { getValidateSiteName } from '../../../APIServices/CustomerAssetService';

export const useValidateSiteName = (
  assetId: string,
  updatedSiteName: string
) => {
  return useQuery({
    queryKey: ['customer-asset-validate-site-name', assetId, updatedSiteName],
    queryFn: async () => getValidateSiteName(assetId, updatedSiteName),
    enabled: false,
  });
};
