import { useMutation } from '@tanstack/react-query';
import { axiosPrivate } from '../../../api/axios';

export const useRequestSystemExtract = () => {
  return useMutation({
    mutationKey: ['request-potential-site-report'],
    mutationFn: (queryParams: URLSearchParams) => {
      return axiosPrivate({
        method: 'GET',
        url: `/impex/export/complete-extract?${queryParams.toString()}`,
      });
    },
  });
};
