import React from 'react';

import { useMutation } from '@tanstack/react-query';

import { updateSiteName } from '../../../APIServices/CustomerAssetService';
import { updateSiteNameType } from '../../../utils/types';

export const useUpdateSiteName = () => {
  return useMutation({
    mutationKey: ['customer-asset-update-site-name'],
    mutationFn: (data: updateSiteNameType) => updateSiteName(data),
  });
};
