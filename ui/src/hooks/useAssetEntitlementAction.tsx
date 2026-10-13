import { useRef, useState } from 'react';

import { useMutation } from '@tanstack/react-query';
import { isAxiosError } from 'axios';

import { createManualUpdateRequest } from '../APIServices/ManualUpdateRequestService';
import { ManualUpdateRequestZodValidation } from '../components/NCR/NCRAssetList/validations/ManualUpdateRequestZodValidation';
import { AssetType } from '../models/AssetType';
import { ManualUpdateRequest } from '../models/ManualUpdateRequest';
import { EntitlementType } from '../utils/types';

interface UseAssetEntitlementActionOptions {
  actionType: ManualUpdateRequest['actionType'];
  getRowKey: (row: AssetType) => string;
  onSuccess: () => void;
  onError: (message: string) => void;
}

const useAssetEntitlementAction = ({
  actionType,
  getRowKey,
  onSuccess,
  onError,
}: UseAssetEntitlementActionOptions) => {
  const [currentAsset, setCurrentAsset] = useState<AssetType | null>(null);
  const [requesterNote, setRequesterNote] = useState('');
  const [noteTouched, setNoteTouched] = useState(false);
  const [submittedKeys, setSubmittedKeys] = useState<string[]>([]);
  const submissionInFlight = useRef(false);

  const resetSession = () => {
    setCurrentAsset(null);
    setRequesterNote('');
    setNoteTouched(false);
  };

  const mutation = useMutation({
    mutationKey: ['asset-manual-update-request', actionType],
    retry: false,
    mutationFn: async ({
      request,
    }: {
      request: ManualUpdateRequest;
      key: string;
    }) => {
      const response = await createManualUpdateRequest(request);
      if (response.status !== 201) {
        throw new Error('Manual update request was not created.');
      }
    },
    onSuccess: (_, { key }) => {
      setSubmittedKeys((previous) => [...new Set([...previous, key])]);
      resetSession();
      onSuccess();
    },
    onError: (error: Error) => {
      const message = isAxiosError<{ message?: string }>(error)
        ? error.response?.data?.message
        : undefined;
      onError(
        typeof message === 'string' && message.trim()
          ? message
          : `Failed to submit ${
              actionType === 'ADD' ? 'add' : 'cancellation'
            } request. Please try again.`
      );
    },
    onSettled: () => {
      submissionInFlight.current = false;
    },
  });

  const validation = ManualUpdateRequestZodValidation.safeParse({
    assetId: currentAsset?.assetId ?? '',
    requesterNote,
    actionType,
  });
  const noteError =
    noteTouched && !validation.success
      ? validation.error.issues.find(
          (issue) => issue.path[0] === 'requesterNote'
        )?.message
      : undefined;
  const canSubmit = Boolean(
    currentAsset && validation.success && !mutation.isPending
  );

  const start = (row: AssetType) => {
    const isEligible =
      actionType === 'ADD'
        ? row.entitlement === EntitlementType.NOT_ENTITLED
        : row.entitlement === EntitlementType.ENTITLED ||
          row.entitlement === EntitlementType.REVIEW_ENTITLEMENTS;
    if (submissionInFlight.current || !isEligible) return;
    resetSession();
    mutation.reset();
    setCurrentAsset(row);
  };

  const handleRequesterNoteChange = (note: string) => {
    if (submissionInFlight.current) return;
    setRequesterNote(note);
    setNoteTouched(true);
  };

  const closeDrawer = () => {
    if (!submissionInFlight.current) resetSession();
  };

  const submit = () => {
    if (!currentAsset || submissionInFlight.current) return;
    setNoteTouched(true);
    if (!validation.success) {
      const assetError = validation.error.issues.find(
        (issue) => issue.path[0] === 'assetId'
      );
      if (assetError) onError(assetError.message);
      return;
    }
    submissionInFlight.current = true;
    mutation.mutate({ request: validation.data, key: getRowKey(currentAsset) });
  };

  return {
    actionType,
    isDrawerOpen: Boolean(currentAsset),
    currentAsset,
    canSubmit,
    requesterNote,
    noteError,
    setRequesterNote: handleRequesterNoteChange,
    submittedKeys,
    isSubmitting: mutation.isPending,
    start,
    closeDrawer,
    submit,
  };
};

export type AssetEntitlementAction = ReturnType<
  typeof useAssetEntitlementAction
>;

export default useAssetEntitlementAction;
