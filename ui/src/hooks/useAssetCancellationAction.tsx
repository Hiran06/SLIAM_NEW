import { useRef, useState } from 'react';

import { useMutation } from '@tanstack/react-query';

import AssetService from '../APIServices/AssetService';
import { createCancellationRequest } from '../APIServices/ManualUpdateRequestService';
import { AssetType } from '../models/AssetType';
import { EntitlementType } from '../utils/types';

interface UseAssetCancellationActionOptions {
  getRowKey: (row: AssetType) => string;
  requester: string;
  onSuccess: () => void;
  onError: (message: string) => void;
}

const useAssetCancellationAction = ({
  getRowKey,
  requester,
  onSuccess,
  onError,
}: UseAssetCancellationActionOptions) => {
  const [currentAsset, setCurrentAsset] = useState<AssetType | null>(null);
  const [requesterNote, setRequesterNote] = useState('');
  const [submittedKeys, setSubmittedKeys] = useState<string[]>([]);
  const submissionInFlight = useRef(false);

  const resetSession = () => {
    setCurrentAsset(null);
    setRequesterNote('');
  };

  const mutation = useMutation({
    mutationKey: ['asset-cancellation-request'],
    mutationFn: async ({
      row,
      note,
    }: {
      row: AssetType;
      note: string;
    }) => {
      if (!requester.trim()) {
        throw new Error('Unable to identify the requester. Please sign in again.');
      }
      let itemInstance = row.itemInstance?.trim();
      if (!itemInstance) {
        try {
          const { data } = await AssetService.getAssetById(row.assetId);
          itemInstance = data.itemInstance?.trim();
        } catch {
          throw new Error('Failed to load asset details. Please try again.');
        }
      }
      if (!itemInstance) {
        throw new Error('An item instance is required to submit a cancellation request.');
      }

      try {
        const response = await createCancellationRequest({
          itemInstance,
          requesterNote: note,
          actionType: 'CANCEL',
          requester: requester.trim(),
        });
        if (response.status !== 201) {
          throw new Error('Cancellation request was not created.');
        }
      } catch {
        throw new Error('Failed to submit cancellation request. Please try again.');
      }
    },
    onSuccess: (_, { row }) => {
      const key = getRowKey(row);
      setSubmittedKeys((previous) => [...new Set([...previous, key])]);
      resetSession();
      onSuccess();
    },
    onError: (error: Error) => onError(error.message),
    onSettled: () => {
      submissionInFlight.current = false;
    },
  });

  const canSubmit = Boolean(currentAsset && requesterNote.trim());

  const start = (row: AssetType) => {
    if (submissionInFlight.current || row.entitlement !== EntitlementType.ENTITLED) return;
    resetSession();
    mutation.reset();
    setCurrentAsset(row);
  };

  const closeDrawer = () => {
    if (!submissionInFlight.current) resetSession();
  };

  const submit = () => {
    if (!currentAsset || !canSubmit || submissionInFlight.current) return;
    submissionInFlight.current = true;
    mutation.mutate({ row: currentAsset, note: requesterNote.trim() });
  };

  return {
    isDrawerOpen: Boolean(currentAsset),
    currentAsset,
    canSubmit,
    requesterNote,
    setRequesterNote,
    submittedKeys,
    isSubmitting: mutation.isPending,
    start,
    closeDrawer,
    submit,
  };
};

export type AssetCancellationAction = ReturnType<typeof useAssetCancellationAction>;

export default useAssetCancellationAction;