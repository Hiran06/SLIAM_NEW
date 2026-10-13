import { axiosPrivate } from '../api/axios';
import { ManualUpdateRequest } from '../models/ManualUpdateRequest';

export const createManualUpdateRequest = (request: ManualUpdateRequest) =>
  axiosPrivate<string>({
    url: '/manual-update-requests',
    method: 'POST',
    data: request,
  });
