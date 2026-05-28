import { useQuery } from '@tanstack/react-query';
import CSVService from '../../../APIServices/CSVService';

export const useUploadLogs = (
  page: number,
  pageSize: number,
  filters: string,
  sortBy: string,
  sortOrder: string
) => {
  return useQuery({
    queryKey: ['upload-logs', page, pageSize, filters, sortBy, sortOrder],
    queryFn: () =>
      CSVService.getUploadLogs(page, pageSize, filters, sortBy, sortOrder),
  });
};
