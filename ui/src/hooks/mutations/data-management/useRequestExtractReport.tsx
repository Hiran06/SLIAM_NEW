import { useMutation } from '@tanstack/react-query';
import { axiosPrivate } from '../../../api/axios';

export const useRequestExtractReport = () => {
  return useMutation({
    mutationKey: ['request-potential-site-report'],
    mutationFn: () => {
      return axiosPrivate({
        method: 'GET',
        url: `/impex/export/unknown-site-geo-scan-report`,
      });
    },
  });
};
