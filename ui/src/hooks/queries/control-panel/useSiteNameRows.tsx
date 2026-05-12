import { useQuery } from '@tanstack/react-query';

import { getAllSiteNameRows } from '../../../APIServices/ControlPanelServices';
import type { MultiFilters } from '../../../utils/types';

export const useSiteNameRows = (
  page: number,
  pageSize: number,
  multipleFilters: MultiFilters[] | null,
  statusFilter: string,
  sortBy?: string,
  sortOrder?: string
) => {
  return useQuery({
    queryKey: [
      'site-name-rows',
      page,
      pageSize,
      multipleFilters,
      statusFilter,
      sortBy,
      sortOrder,
    ],
    queryFn: async () =>
      getAllSiteNameRows(
        page,
        pageSize,
        multipleFilters,
        statusFilter,
        sortBy,
        sortOrder
      ),
  });
};
