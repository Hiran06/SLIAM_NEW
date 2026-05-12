import { useMutation } from '@tanstack/react-query';
import { axiosPrivate } from '../../../api/axios';

type DownloadExtractVariables = {
  logId: string;
  fileName: string;
  fileType: string;
};

export const useDownloadExtract = () => {
  return useMutation({
    mutationKey: ['download-reports'],
    mutationFn: ({ logId, fileType }: DownloadExtractVariables) => {
      return axiosPrivate({
        method: 'GET',
        url: `/impex/import/logs/${logId}/${fileType}`,
        responseType: 'blob',
      });
    },
    onSuccess: (response, { fileName }) => {
      const downloadUrl = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.setAttribute('download', fileName);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(downloadUrl);
    },
  });
};
