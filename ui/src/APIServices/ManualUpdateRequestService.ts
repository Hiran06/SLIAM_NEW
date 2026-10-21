import { axiosPrivate } from '../api/axios';
import {
  ManualUpdateControlPanelField,
  ManualUpdateControlPanelRow,
  ManualUpdateStatus,
  ManualUpdateStatusCounts,
  ManualUpdateStatusUpdate,
} from '../models/ManualUpdateControlPanel';
import { ManualUpdateRequest } from '../models/ManualUpdateRequest';
import { MultiFilters } from '../utils/types';

export interface ManualUpdateControlPanelQuery {
  multipleFilters?: MultiFilters[] | null;
  status?: ManualUpdateStatus | '';
  sortBy?: ManualUpdateControlPanelField;
  sortOrder?: string;
}

const controlPanelParams = ({
  multipleFilters,
  status,
  sortBy = 'requestDate',
  sortOrder = 'desc',
}: ManualUpdateControlPanelQuery) => ({
  ...Object.fromEntries(
    (multipleFilters ?? []).map(({ searchKey, searchValue }) => [
      searchKey,
      searchValue,
    ])
  ),
  ...(status ? { status } : {}),
  sortBy,
  sortOrder,
});

export const getManualUpdateControlPanelRows = (
  page: number,
  size: number,
  query: ManualUpdateControlPanelQuery,
  signal?: AbortSignal
) =>
  axiosPrivate<ManualUpdateControlPanelRow[]>({
    url: '/manual-update-requests/control-panel',
    method: 'GET',
    params: { ...controlPanelParams(query), page, size },
    signal,
  });

export const getManualUpdateStatusCounts = (signal?: AbortSignal) =>
  axiosPrivate<ManualUpdateStatusCounts>({
    url: '/manual-update-requests/control-panel/status-counts',
    method: 'GET',
    signal,
  });

export const exportManualUpdateControlPanel = (
  query: ManualUpdateControlPanelQuery
) =>
  axiosPrivate<Blob>({
    url: '/manual-update-requests/control-panel/export',
    method: 'GET',
    params: controlPanelParams(query),
    responseType: 'blob',
  });

export const createManualUpdateRequest = (request: ManualUpdateRequest) =>
  axiosPrivate<string>({
    url: '/manual-update-requests',
    method: 'POST',
    data: request,
  });

export const updateManualUpdateRequestStatus = (
  request: ManualUpdateStatusUpdate
) =>
  axiosPrivate<string>({
    url: '/manual-update-requests/control-panel/status-update',
    method: 'PATCH',
    data: request,
  });
