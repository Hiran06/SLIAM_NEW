import { useRef, useState } from 'react';

import { useMutation } from '@tanstack/react-query';
import { isAxiosError } from 'axios';

import { createManualUpdateRequest } from '../APIServices/ManualUpdateRequestService';
import { ManualUpdateRequestZodValidation } from '../components/NCR/NCRAssetList/validations/ManualUpdateRequestZodValidation';
import { AssetType } from '../models/AssetType';
import { ManualUpdateRequest } from '../models/ManualUpdateRequest';
import { SiteSearchResultType } from '../models/SiteSearchResultType';
import { EntitlementType } from '../utils/types';

interface UseAssetEntitlementActionOptions {
  actionType: ManualUpdateRequest['actionType'];
  getRowKey: (row: AssetType) => string;
  onSuccess: () => void;
  onError: (message: string) => void;
}

type PhysicalLocationAnswer = 'yes' | 'no';

const actionLabels: Record<ManualUpdateRequest['actionType'], string> = {
  ADD: 'add',
  ADD_AND_MOVE: 'add & move',
  CANCEL: 'cancellation',
  MOVE: 'move',
};

const useAssetEntitlementAction = ({
  actionType,
  getRowKey,
  onSuccess,
  onError,
}: UseAssetEntitlementActionOptions) => {
  const [currentAsset, setCurrentAsset] = useState<AssetType | null>(null);
  const [requesterNote, setRequesterNote] = useState('');
  const [noteTouched, setNoteTouched] = useState(false);
  const [selectedSite, setSelectedSite] = useState<SiteSearchResultType | null>(
    null
  );
  const [physicalLocationAnswer, setPhysicalLocationAnswer] =
    useState<PhysicalLocationAnswer | null>(null);
  const [submittedKeys, setSubmittedKeys] = useState<string[]>([]);
  const submissionInFlight = useRef(false);

  const resetSession = () => {
    setCurrentAsset(null);
    setRequesterNote('');
    setNoteTouched(false);
    setSelectedSite(null);
    setPhysicalLocationAnswer(null);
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
    onError: (error: Error, { request }) => {
      const message = isAxiosError<{ message?: string }>(error)
        ? error.response?.data?.message
        : undefined;
      const label = actionLabels[request.actionType];
      onError(
        typeof message === 'string' && message.trim()
          ? message
          : `Failed to submit ${label} request. Please try again.`
      );
    },
    onSettled: () => {
      submissionInFlight.current = false;
    },
  });

  const requestActionType =
    actionType === 'ADD' && physicalLocationAnswer === 'no'
      ? 'ADD_AND_MOVE'
      : actionType;
  const requiresDestinationSite =
    requestActionType === 'MOVE' || requestActionType === 'ADD_AND_MOVE';
  const destinationSiteNbr =
    requiresDestinationSite && selectedSite?.ncrSiteId
      ? selectedSite.ncrSiteId
      : undefined;
  const validation = ManualUpdateRequestZodValidation.safeParse({
    assetId: currentAsset?.assetId ?? '',
    requesterNote,
    actionType: requestActionType,
    newSiteNbr: destinationSiteNbr,
  });
  const noteError =
    noteTouched && !validation.success
      ? validation.error.issues.find(
          (issue) => issue.path[0] === 'requesterNote'
        )?.message
      : undefined;
  const isLocationAnswered =
    actionType !== 'ADD' || physicalLocationAnswer !== null;
  const canSubmit = Boolean(
    currentAsset &&
      isLocationAnswered &&
      validation.success &&
      !mutation.isPending
  );

  const isEligible = (row: AssetType) =>
    actionType === 'ADD'
      ? row.entitlement === EntitlementType.NOT_ENTITLED
      : row.entitlement === EntitlementType.ENTITLED ||
        row.entitlement === EntitlementType.REVIEW_ENTITLEMENTS;

  const start = (row: AssetType) => {
    if (submissionInFlight.current || !isEligible(row)) return;
    resetSession();
    mutation.reset();
    setCurrentAsset(row);
  };

  const selectSite = (site: SiteSearchResultType) => setSelectedSite(site);

  const clearSelectedSite = () => setSelectedSite(null);

  const handlePhysicalLocationChange = (answer: PhysicalLocationAnswer) => {
    if (submissionInFlight.current) return;
    setPhysicalLocationAnswer(answer);
    setSelectedSite(null);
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
    physicalLocationAnswer,
    setPhysicalLocationAnswer: handlePhysicalLocationChange,
    selectedSite,
    selectSite,
    clearSelectedSite,
    submittedKeys,
    isSubmitting: mutation.isPending,
    isEligible,
    start,
    closeDrawer,
    submit,
  };
};

export type AssetEntitlementAction = ReturnType<
  typeof useAssetEntitlementAction
>;

export default useAssetEntitlementAction;
