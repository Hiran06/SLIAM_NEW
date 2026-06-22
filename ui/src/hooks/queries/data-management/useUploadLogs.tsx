import { useQuery } from '@tanstack/react-query';
import CSVService from '../../../APIServices/CSVService';
import { MultiFilters } from '../../../utils/types';

export const useUploadLogs = (
  page: number,
  pageSize: number,
  multipleFilters: MultiFilters[] | null,
  sortBy: string,
  sortOrder: string
) => {
  return useQuery({
    queryKey: [
      'upload-logs',
      page,
      pageSize,
      multipleFilters,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      CSVService.getUploadLogs(
        page,
        pageSize,
        multipleFilters,
        sortBy,
        sortOrder
      ),
  });
};
