import { useMutation } from '@tanstack/react-query';

import CSVService from '../../../APIServices/CSVService';

export const useProcessUploads = () => {
  return useMutation({
    mutationFn: () => CSVService.processUploads(),
  });
};
