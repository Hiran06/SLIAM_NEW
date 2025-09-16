import React from 'react';

import { useQuery } from '@tanstack/react-query';

import { getValidateServiceTag } from '../../../APIServices/CustomerAssetService';

export const useValidateServiceTag = (
  assetId: string,
  updatedServiceTag: string
) => {
  return useQuery({
    queryKey: [
      'customer-asset-validate-service-tag',
      assetId,
      updatedServiceTag,
    ],
    queryFn: async () => getValidateServiceTag(assetId, updatedServiceTag),
    enabled: false,
  });
};
