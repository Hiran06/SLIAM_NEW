import { useMutation, useQueryClient } from '@tanstack/react-query';

import { updateManualUpdateRequestStatus } from '../../../APIServices/ManualUpdateRequestService';

export const useUpdateManualUpdateRequestStatus = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationKey: ['manual-update-status-update'],
    mutationFn: updateManualUpdateRequestStatus,
    onSuccess: () =>
      queryClient.invalidateQueries({
        queryKey: ['manual-update-control-panel'],
      }),
  });
};
