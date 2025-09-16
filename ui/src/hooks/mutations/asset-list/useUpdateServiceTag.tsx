import React from 'react';

import { useMutation } from '@tanstack/react-query';

import { updateServiceTag } from '../../../APIServices/CustomerAssetService';
import { updateServiceTagType } from '../../../utils/types';

export const useUpdateServiceTag = () => {
  return useMutation({
    mutationKey: ['customer-asset-update-service-tag'],
    mutationFn: (data: updateServiceTagType) => updateServiceTag(data),
  });
};
