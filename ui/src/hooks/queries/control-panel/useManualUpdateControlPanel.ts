import { useQuery } from '@tanstack/react-query';

import {
  getManualUpdateControlPanelRows,
  getManualUpdateStatusCounts,
  ManualUpdateControlPanelQuery,
} from '../../../APIServices/ManualUpdateRequestService';
import {
  MANUAL_UPDATE_STATUSES,
  ManualUpdateStatus,
} from '../../../models/ManualUpdateControlPanel';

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

export const useManualUpdateStatusCounts = () =>
  useQuery({
    queryKey: ['manual-update-control-panel', 'status-counts'],
    queryFn: async ({ signal }) => {
      const response = await getManualUpdateStatusCounts(signal);
      return response.data;
    },
    staleTime: 0,
    gcTime: 0,
    refetchOnMount: 'always',
    refetchOnWindowFocus: 'always',
    refetchOnReconnect: 'always',
  });
