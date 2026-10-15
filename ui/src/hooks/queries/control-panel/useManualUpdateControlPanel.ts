import { useQueries, useQuery } from '@tanstack/react-query';

import {
  getManualUpdateControlPanelRows,
  ManualUpdateControlPanelQuery,
} from '../../../APIServices/ManualUpdateRequestService';
import {
  MANUAL_UPDATE_STATUSES,
  ManualUpdateStatus,
} from '../../../models/ManualUpdateControlPanel';
import { MultiFilters } from '../../../utils/types';

export const MANUAL_UPDATE_STATUS_FILTERS: (ManualUpdateStatus | '')[] = [
  '',
  ...MANUAL_UPDATE_STATUSES,
];

export const useManualUpdateControlPanelRows = (
  page: number,
  pageSize: number,
  query: ManualUpdateControlPanelQuery
) =>
  useQuery({
    queryKey: ['manual-update-control-panel', 'rows', page, pageSize, query],
    queryFn: ({ signal }) =>
      getManualUpdateControlPanelRows(page, pageSize, query, signal),
    staleTime: 0,
    gcTime: 0,
    refetchOnMount: 'always',
    refetchOnWindowFocus: 'always',
    refetchOnReconnect: 'always',
  });

export const useManualUpdateStatusCounts = (
  multipleFilters: MultiFilters[] | null
) =>
  useQueries({
    queries: MANUAL_UPDATE_STATUS_FILTERS.map((status) => ({
      queryKey: [
        'manual-update-control-panel',
        'count',
        multipleFilters,
        status,
      ],
      queryFn: async ({ signal }: { signal: AbortSignal }) => {
        const response = await getManualUpdateControlPanelRows(
          0,
          1,
          { multipleFilters, status },
          signal
        );
        return Number(response.headers['x-total-count']) || 0;
      },
      staleTime: 0,
      gcTime: 0,
      refetchOnMount: 'always' as const,
      refetchOnWindowFocus: 'always' as const,
      refetchOnReconnect: 'always' as const,
    })),
  });
