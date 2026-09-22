import { useEffect, useState } from 'react';

import { useQueryClient } from '@tanstack/react-query';

import { UserRole } from '../auth/AuthProvider';
import { AssetType } from '../models/AssetType';
import { updateSiteNameType } from '../utils/types';
import { useUpdateSiteName } from './mutations/asset-list/useUpdateSiteName';
import { useValidateSiteName } from './queries/asset-list/useValidateSiteName';
import useAuth from './useAuth';
import { SiteNameZodValidation } from '../components/NCR/NCRAssetList/validations/SiteNameZodValidation';
import { useNotificationWithIcon } from './useNotificationWithIcon';

const useSiteNameUpdate = (
  customerAssets: AssetType[],
  tableRefresh: () => void,
  refetch: () => void
) => {
  const { openNotificationWithIcon, contextHolder: siteNameContextHolder } =
    useNotificationWithIcon();
  const { auth } = useAuth();
  const queryClient = useQueryClient();
  const [siteNameUpdate, setSiteNameUpdate] = useState<{
    assetId: string;
    siteName: string;
    validateMessage: string[];
  } | null>(null);

  const [updateSiteNamePayload, setUpdateSiteNamePayload] =
    useState<updateSiteNameType | null>(null);

  const [siteNameError, setSiteNameError] = useState('');
  const [siteNameNoteError, setSiteNameNoteError] = useState(false);

  const {
    data: siteNameValidation,
    refetch: siteNameValidationRefetch,
    isFetching: siteNameValidateFetch,
  } = useValidateSiteName(
    siteNameUpdate?.assetId || '',
    siteNameUpdate?.siteName || ''
  );

  const updateSiteNameMutation = useUpdateSiteName();

  const resetSiteName = () => {
    tableRefresh();
    setSiteNameUpdate(null);
    setUpdateSiteNamePayload(null);
    setSiteNameError('');
    queryClient.invalidateQueries({
      queryKey: [
        'customer-asset-list',
        'customer-asset-validate-site-name',
        'site-name-rows',
        'site-name-status-count',
      ],
    });
  };

  const handleSiteNameEdit = (record: AssetType) => {
    setSiteNameUpdate(null);
    setSiteNameNoteError(false);
    setSiteNameUpdate({
      assetId: record.assetId,
      siteName: record.siteName || '',
      validateMessage: [],
    });
  };

  const handleOkSiteName = async () => {
    const currentAsset: AssetType = customerAssets?.find(
      (asset: AssetType) => asset.assetId === siteNameUpdate?.assetId
    ) as AssetType;

    if (
      currentAsset?.siteName?.toLocaleLowerCase() ===
      siteNameUpdate?.siteName?.trim().toLocaleLowerCase()
    ) {
      setSiteNameError(
        'No changes detected. Please update the Site Name to proceed.'
      );
      return;
    }
    const zodValidationResponse = await SiteNameZodValidation.safeParseAsync(
      siteNameUpdate
    );

    if (!zodValidationResponse.success) {
      const errorMessage = JSON.parse(zodValidationResponse.error.message);
      setSiteNameError(errorMessage[0].message);
      return;
    }

    siteNameValidationRefetch();
  };

  useEffect(() => {
    if (!siteNameValidateFetch) {
      if (siteNameValidation?.message) {
        setSiteNameUpdate((prev) => {
          if (prev === null) return prev;
          return {
            ...prev,
            validateMessage: siteNameValidation.message,
          };
        });
        setUpdateSiteNamePayload({
          assetId: siteNameUpdate?.assetId || '',
          newSiteNameValue: siteNameUpdate?.siteName || '',
          note: '',
        });
      }
    }
  }, [siteNameValidateFetch]);

  const handleCancelSiteName = () => {
    setSiteNameUpdate(null);
    setSiteNameError('');
  };

  const handleSiteNameValueChange = (value: string) => {
    if (siteNameError) {
      setSiteNameError('');
    }
    if (siteNameUpdate) {
      setSiteNameUpdate((prev) =>
        prev ? { ...prev, siteName: value, validateMessage: [''] } : null
      );
    }
    setSiteNameNoteError(false);
  };
  const handleSiteNameValueNoteChange = (value: string) => {
    if (updateSiteNamePayload) {
      setUpdateSiteNamePayload((prev) => {
        if (prev === null) return prev;
        return {
          ...prev,
          note: value,
        };
      });
      setSiteNameNoteError(false);
    }
  };

  const handleUpdateSiteName = async () => {
    if (!updateSiteNamePayload) {
      return;
    }

    if (
      updateSiteNamePayload.note.trim() === '' &&
      !auth.roles.includes(UserRole.client)
    ) {
      setSiteNameNoteError(true);
      return;
    }

    const updateResponse = await updateSiteNameMutation.mutateAsync(
      updateSiteNamePayload
    );
    if (updateResponse.status === 200) {
      openNotificationWithIcon(
        'success',
        'Site Name Update',
        'Site Name updated successfully.'
      );
      resetSiteName();
      tableRefresh();
      refetch(); // to reflect the updated site name in the table
      setSiteNameNoteError(false);
    } else {
      openNotificationWithIcon(
        'error',
        'Site Name Update',
        'Failed to update Site Name.'
      );
    }
  };

  const canUpdateSiteName = () => {
    if (
      siteNameValidation?.status === 200 &&
      Array.isArray(siteNameUpdate?.validateMessage) &&
      siteNameUpdate.validateMessage.length > 0
    ) {
      return true;
    }
    return false;
  };

  return {
    handleSiteNameEdit,
    handleOkSiteName,
    handleCancelSiteName,
    handleSiteNameValueChange,
    handleSiteNameValueNoteChange,
    handleUpdateSiteName,
    resetSiteName,
    canUpdateSiteName,
    siteNameUpdate,
    siteNameValidation,
    siteNameValidateFetch,
    updateSiteNameMutation,
    siteNameError,
    siteNameNoteError,
    siteNameContextHolder,
  };
};

export default useSiteNameUpdate;
