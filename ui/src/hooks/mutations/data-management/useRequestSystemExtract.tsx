import { useMutation } from '@tanstack/react-query';
import { axiosPrivate } from '../../../api/axios';

export const useRequestSystemExtract = () => {
  return useMutation({
    mutationKey: ['request-potential-site-report'],
    mutationFn: (requestBody: { fileType: string; customerNbr: string }) => {
      return axiosPrivate({
        method: 'POST',
        url: `/impex/export/complete-extract`,
        data: {
          fileType: requestBody.fileType,
          customerNbr: requestBody.customerNbr,
        },
      });
    },
  });
};
