import { useQuery } from '@tanstack/react-query';
import CSVService from '../../../APIServices/CSVService';

export const useUploadLogsSummary = () => {
  return useQuery({
    queryKey: ['last-latest-uploads'],
    queryFn: () => CSVService.getLastUploadLogs(),
    staleTime: 0,
  });
};
