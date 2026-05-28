import { useQuery } from '@tanstack/react-query';

import { getAllServiceTagRows } from '../../../APIServices/ControlPanelServices';
import type { MultiFilters } from '../../../utils/types';

export const useServiceTagRows = (
  page: number,
  pageSize: number,
  multipleFilters: MultiFilters[] | null,
  statusFilter: string,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: [
      'service-tag-rows',
      page,
      pageSize,
      multipleFilters,
      statusFilter,
      sortBy,
      sortOrder,
    ],
    queryFn: async () =>
      getAllServiceTagRows(
        page,
        pageSize,
        multipleFilters,
        statusFilter,
        sortBy,
        sortOrder
      ),
  });
};
