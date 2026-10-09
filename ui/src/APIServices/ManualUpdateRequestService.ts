import { axiosPrivate } from '../api/axios';
import { CancellationRequest } from '../models/ManualUpdateRequest';

export const createCancellationRequest = (request: CancellationRequest) =>
  axiosPrivate<string>({
    url: '/manual-update-requests',
    method: 'POST',
    data: request,
  });
