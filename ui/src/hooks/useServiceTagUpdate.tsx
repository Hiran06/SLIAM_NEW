import { useEffect, useState } from 'react';

import { useQueryClient } from '@tanstack/react-query';

import useAuth from './useAuth';
import { UserRole } from '../auth/AuthProvider';
import { ServiceTagZodValidation } from '../components/NCR/NCRAssetList/validations/ServiceTagZodValidation';
import { updateServiceTagType } from '../utils/types';
import { useUpdateServiceTag } from './mutations/asset-list/useUpdateServiceTag';
import { useValidateServiceTag } from './queries/asset-list/useValidateServiceTag';
import { AssetType } from '../models/AssetType';
import { useNotificationWithIcon } from './useNotificationWithIcon';

const useServiceTagUpdate = (
  customerAssets: AssetType[],
  tableRefresh: () => void,
  refetch: () => void
) => {
  const { openNotificationWithIcon, contextHolder: serviceTagContextHolder } =
    useNotificationWithIcon();
  const { auth } = useAuth();
  const queryClient = useQueryClient();
  const [serviceTagUpdate, setServiceTagUpdate] = useState<{
    assetId: string;
    serviceTag: string;
    validateMessage: string[];
  } | null>(null);

  const [updateServiceTagPayload, setUpdateServiceTagPayload] =
    useState<updateServiceTagType | null>(null);

  const [serviceTagError, setServiceTagError] = useState('');
  const [serviceTagNoteError, setServiceTagNoteError] = useState(false);

  const {
    data: serviceTagValidation,
    refetch: serviceTagValidationRefetch,
    isFetching: serviceTagValidateFetch,
  } = useValidateServiceTag(
    serviceTagUpdate?.assetId || '',
    serviceTagUpdate?.serviceTag || ''
  );

  const updateServiceTagMutation = useUpdateServiceTag();

  const resetServiceTag = () => {
    tableRefresh();
    setServiceTagUpdate(null);
    setUpdateServiceTagPayload(null);
    setServiceTagError('');
    queryClient.invalidateQueries({
      queryKey: [
        'customer-asset-list',
        'customer-asset-validate-service-tag',
        'service-tag-status-count',
        'service-tag-rows',
      ],
    });
  };

  const handleServiceTageEdit = (record: AssetType) => {
    setServiceTagUpdate(null);
    setServiceTagNoteError(false);
    setServiceTagUpdate({
      assetId: record.assetId,
      serviceTag: record.serviceTag || '',
      validateMessage: [],
    });
  };

  const handleOkServiceTag = async () => {
    const currentAsset: AssetType = customerAssets?.find(
      (asset: AssetType) => asset.assetId === serviceTagUpdate?.assetId
    ) as AssetType;

    if (
      currentAsset?.serviceTag?.toLocaleLowerCase() ===
      serviceTagUpdate?.serviceTag?.trim().toLocaleLowerCase()
    ) {
      setServiceTagError(
        'No changes detected. Please update the Service Tag to proceed.'
      );
      return;
    }

    const zodValidationResponse = await ServiceTagZodValidation.safeParseAsync(
      serviceTagUpdate
    );

    if (!zodValidationResponse.success) {
      const errorMessage = JSON.parse(zodValidationResponse.error.message);
      setServiceTagError(errorMessage[0].message);
      return;
    }

    serviceTagValidationRefetch();
  };

  useEffect(() => {
    if (!serviceTagValidateFetch) {
      if (serviceTagValidation?.message) {
        setUpdateServiceTagPayload({
          assetId: serviceTagUpdate?.assetId || '',
          newServiceTagValue: serviceTagUpdate?.serviceTag || '',
          note: '',
        });
        setServiceTagUpdate((prev) => {
          if (prev === null) return prev;
          return {
            ...prev,
            validateMessage: serviceTagValidation.message,
          };
        });
      }
    }
  }, [serviceTagValidateFetch]);

  const handleCancelServiceTag = () => {
    setServiceTagUpdate(null);
    setServiceTagError('');
  };

  const handleServiceTagValueChange = (value: string) => {
    if (serviceTagError) {
      setServiceTagError('');
    }
    if (serviceTagUpdate) {
      setServiceTagUpdate((prev) =>
        prev ? { ...prev, serviceTag: value, validateMessage: [''] } : null
      );
    }
    setServiceTagNoteError(false);
  };

  const handleServiceTagValueNoteChange = (value: string) => {
    if (updateServiceTagPayload) {
      setUpdateServiceTagPayload((prev) => {
        if (prev === null) return prev;
        return {
          ...prev,
          note: value,
        };
      });
      setServiceTagNoteError(false);
    }
  };

  const handleUpdateServiceTag = async () => {
    if (!updateServiceTagPayload) {
      return;
    }

    if (
      updateServiceTagPayload.note.trim() === '' &&
      !auth.roles.includes(UserRole.client)
    ) {
      setServiceTagNoteError(true);
      return;
    }

    const updateResponse = await updateServiceTagMutation.mutateAsync(
      updateServiceTagPayload
    );

    if (updateResponse.status === 200) {
      openNotificationWithIcon(
        'success',
        'Service Tag Update',
        'Service Tag updated successfully.'
      );
      resetServiceTag();
      tableRefresh();
      refetch(); // to reflect the updated site name in the table
      setServiceTagNoteError(false);
    } else {
      openNotificationWithIcon(
        'error',
        'Service Tag Update',
        'Failed to update Service Tag.'
      );
    }
  };
  const canUpdateServiceTag = () => {
    if (
      serviceTagValidation?.status === 200 &&
      Array.isArray(serviceTagUpdate?.validateMessage) &&
      serviceTagUpdate.validateMessage.length > 0
    ) {
      return true;
    }
    return false;
  };

  return {
    handleServiceTageEdit,
    handleOkServiceTag,
    handleCancelServiceTag,
    handleServiceTagValueChange,
    handleServiceTagValueNoteChange,
    handleUpdateServiceTag,
    resetServiceTag,
    canUpdateServiceTag,
    serviceTagUpdate,
    serviceTagValidation,
    serviceTagValidateFetch,
    updateServiceTagMutation,
    serviceTagError,
    serviceTagNoteError,
    serviceTagContextHolder,
  };
};

export default useServiceTagUpdate;
