/* eslint-disable react/no-array-index-key */
/* eslint-disable no-nested-ternary */
/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-underscore-dangle */
import React, { useEffect, useState } from 'react';

import {
  CheckCircleFilled,
  CloseCircleFilled,
  CloseCircleOutlined,
  FormOutlined,
} from '@ant-design/icons';
import { useQueryClient } from '@tanstack/react-query';
import {
  Col,
  Button,
  Table,
  Card,
  notification,
  Form,
  Input,
  Modal,
  Spin,
  Alert,
  Tooltip,
} from 'antd';
import { ColumnsType } from 'antd/es/table';
import { AxiosError } from 'axios';

import { filterMap, filterValue } from './AssetListFilterNameConstants';
import AssetMapExport from './AssetMapExport';
import TableAssetMapColFilters from './TableAssetMapColFilters';
import { ServiceTagZodValidation } from './validations/ServiceTagZodValidation';
import { SiteNameZodValidation } from './validations/SiteNameZodValidation';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import { useUpdateServiceTag } from '../../../hooks/mutations/asset-list/useUpdateServiceTag';
import { useUpdateSiteName } from '../../../hooks/mutations/asset-list/useUpdateSiteName';
import { useGetAllAssets } from '../../../hooks/queries/asset-list/useGetAllAssets';
import { useValidateServiceTag } from '../../../hooks/queries/asset-list/useValidateServiceTag';
import { useValidateSiteName } from '../../../hooks/queries/asset-list/useValidateSiteName';
import useAuth from '../../../hooks/useAuth';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { AssetType } from '../../../models/AssetType';
import './NCRAssetList.scss';
import {
  NotificationType,
  updateServiceTagType,
  updateSiteNameType,
} from '../../../utils/types';
import TableCustomSorter from '../../comman/TableCustomSorter';
import Loader from '../../Loader/Loader';

const AssetListCardTitle = (customerName: string) => {
  return (
    <div className="flex justify-between items-center">
      <h2>Asset List</h2>
      <h2>{customerName}</h2>
    </div>
  );
};

const NCRAssetList = () => {
  const { auth, setAuth } = useAuth();

  const [api, contextHolder] = notification.useNotification();
  const queryClient = useQueryClient();
  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string,
    duration?: number
  ) => {
    api[type]({
      message: title,
      description,
      duration: duration || 20,
    });
  };
  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);

  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  const user = JSON.parse(localStorage.getItem('user') as string);

  const [serviceTagUpdate, setServiceTagUpdate] = useState<{
    assetId: string;
    serviceTag: string;
    validateMessage: string[];
  } | null>(null);

  const [siteNameUpdate, setSiteNameUpdate] = useState<{
    assetId: string;
    siteName: string;
    validateMessage: string[];
  } | null>(null);

  const [updateServiceTagPayload, setUpdateServiceTagPayload] =
    useState<updateServiceTagType | null>(null);

  const [updateSiteNamePayload, setUpdateSiteNamePayload] =
    useState<updateSiteNameType | null>(null);

  const [serviceTagError, setServiceTagError] = useState('');

  const [siteNameError, setSiteNameError] = useState('');

  const {
    data: customerAssets,
    isPending,
    refetch,
    status: customerAssetsStatus,
    error: customerAssetsError,
  } = useGetAllAssets(page, pageSize, multipleFilters, sortBy, sortOrder);

  const {
    data: serviceTagValidation,
    refetch: serviceTagValidationRefetch,
    isFetching: serviceTagValidateFetch,
  } = useValidateServiceTag(
    serviceTagUpdate?.assetId || '',
    serviceTagUpdate?.serviceTag || ''
  );

  const {
    data: siteNameValidation,
    refetch: siteNameValidationRefetch,
    isFetching: siteNameValidateFetch,
  } = useValidateSiteName(
    siteNameUpdate?.assetId || '',
    siteNameUpdate?.siteName || ''
  );

  const updateServiceTagMutation = useUpdateServiceTag();

  const updateSiteNameMutation = useUpdateSiteName();

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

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

  const handlePageChange = (pagination: any) => {
    resetServiceTag();
    resetSiteName();
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  useEffect(() => {
    resetServiceTag();
    resetSiteName();
    refetch();
  }, [multipleFilters]);

  const handleSort = (column: string) => {
    if (sortBy === column && sortOrder === '') {
      setSortOrder('desc');
      return;
    }
    if (sortBy === column && sortOrder === 'desc') {
      setSortOrder('asc');
      return;
    }
    if (sortBy === column && sortOrder === 'asc') {
      setSortBy('');
      setSortOrder('');
      return;
    }
    if (sortBy !== column) {
      setSortBy(column);
      setSortOrder('desc');
      return;
    }
    if (multipleFilters === null) {
      tableRefresh();
    }
  };

  const handleServiceTageEdit = (record: AssetType) => {
    setServiceTagUpdate(null);
    setServiceTagUpdate({
      assetId: record.assetId,
      serviceTag: record.serviceTag || '',
      validateMessage: [],
    });
  };
  const handleSiteNameEdit = (record: AssetType) => {
    setSiteNameUpdate(null);
    setSiteNameUpdate({
      assetId: record.assetId,
      siteName: record.siteName || '',
      validateMessage: [],
    });
  };

  const handleOkServiceTag = async () => {
    const currentAsset: AssetType = customerAssets?.data.find(
      (asset: AssetType) => asset.assetId === serviceTagUpdate?.assetId
    );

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
        prev ? { ...prev, serviceTag: value } : null
      );
    }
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
    }
  };

  const handleUpdateServiceTag = async () => {
    if (!updateServiceTagPayload) {
      return;
    }
    setUpdateServiceTagPayload((prev) => {
      if (prev === null) return prev;
      return {
        ...prev,
        note: '',
      };
    });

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
    } else {
      openNotificationWithIcon(
        'error',
        'Service Tag Update',
        'Failed to update Service Tag.'
      );
    }
  };

  const handleOkSiteName = async () => {
    const currentAsset: AssetType = customerAssets?.data.find(
      (asset: AssetType) => asset.assetId === siteNameUpdate?.assetId
    );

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
      setSiteNameUpdate((prev) => (prev ? { ...prev, siteName: value } : null));
    }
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
    }
  };

  const handleUpdateSiteName = async () => {
    if (!updateSiteNamePayload) {
      return;
    }
    setUpdateSiteNamePayload((prev) => {
      if (prev === null) return prev;
      return {
        ...prev,
        note: '',
      };
    });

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
    } else {
      openNotificationWithIcon(
        'error',
        'Site Name Update',
        'Failed to update Site Name.'
      );
    }
  };

  const columns: ColumnsType<AssetType> = [
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('address')}>
          <TableCustomSorter
            title="Address"
            sortOrder={sortOrder}
            column="address"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `address`,
      dataIndex: `addressLine1`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'address',
          'Address',
          setMultipleFilters,
          multipleFilters
        ),
      render: (text, record) => (
        <div style={{ wordWrap: 'break-word', wordBreak: 'break-word' }}>
          {text}
        </div>
      ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('city')}>
          <TableCustomSorter
            title="City"
            sortOrder={sortOrder}
            column="city"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `city`,
      dataIndex: `city`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'city',
          'City',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('state')}>
          <TableCustomSorter
            title="State"
            sortOrder={sortOrder}
            column="state"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `state`,
      dataIndex: `state`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'state',
          'State',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('siteName')}>
          <TableCustomSorter
            title="Site Name"
            sortOrder={sortOrder}
            column="siteName"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `siteName`,
      dataIndex: `siteName`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'siteName',
          'Site Name',
          setMultipleFilters,
          multipleFilters
        ),
      width: '20%',
      render: (_, record: AssetType) => {
        return record.assetId !== siteNameUpdate?.assetId ? (
          <div className="flex items-center justify-between gap-2 w-full">
            <span className="text-sm self-center w-3/4">{record.siteName}</span>
            <Tooltip
              title="Click here to edit Site Name"
              trigger="hover"
              destroyOnHidden
            >
              <FormOutlined
                onClick={() => handleSiteNameEdit(record)}
                className="self-center text-ncr-brand-dark-teal text-base font-extrabold"
              />
            </Tooltip>
          </div>
        ) : (
          <span className="text-sm self-center w-3/4">{record.siteName}</span>
        );
      },
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('serialNbr')}>
          <TableCustomSorter
            title="Serial Number"
            sortOrder={sortOrder}
            column="serialNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `serialNbr`,
      dataIndex: `serialNbr`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'serialNbr',
          'Serial Number',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('serviceTag')}
        >
          <TableCustomSorter
            title="Service Tag"
            sortOrder={sortOrder}
            column="serviceTag"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `serviceTag`,
      dataIndex: `serviceTag`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'serviceTag',
          'Service Tag',
          setMultipleFilters,
          multipleFilters
        ),
      width: '12%',
      render: (_, record: AssetType) => {
        return record.assetId !== serviceTagUpdate?.assetId ? (
          <div className="flex items-center justify-between gap-2 w-full">
            <span className="text-sm self-center w-3/4">
              {record.serviceTag}
            </span>
            <Tooltip title="Click here to edit Service Tag" trigger="hover">
              <FormOutlined
                onClick={() => handleServiceTageEdit(record)}
                className="self-center text-ncr-brand-dark-teal text-base font-extrabold"
              />
            </Tooltip>
          </div>
        ) : (
          <span className="text-sm self-center w-3/4">{record.serviceTag}</span>
        );
      },
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('productId')}>
          <TableCustomSorter
            title="PID / Model"
            sortOrder={sortOrder}
            column="productId"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `productId`,
      dataIndex: `productId`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'productId',
          'PID / Model',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('installedTs')}
        >
          <TableCustomSorter
            title="Install Date"
            sortOrder={sortOrder}
            column="installedTs"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `installedTs`,
      dataIndex: `installedTs`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'installedTs',
          'Install Date',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: 'Entitlement',
      key: `entitlement`,
      dataIndex: `entitlement`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'entitlement',
          'Entitlement',
          setMultipleFilters,
          multipleFilters
        ),
      render: (text, record) => {
        return (
          <>
            {record.entitlement ? (
              <CheckCircleFilled className="text-green-700 text-xl" />
            ) : (
              <CloseCircleFilled className="text-red-500 text-xl" />
            )}
          </>
        );
      },
    },
    /* {
      title: `Actions`,
      key: `actions`,
      dataIndex: `actions`,
    }, */
  ];

  if (auth?.roles.includes('ncr-admin') || auth?.roles.includes('ncr-user')) {
    columns.splice(6, 0, {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('customerNbr')}
        >
          <TableCustomSorter
            title="Customer Nbr"
            sortOrder={sortOrder}
            column="customerNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `customerNbr`,
      dataIndex: `customerNbr`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'customerNbr',
          'Customer Nbr',
          setMultipleFilters,
          multipleFilters
        ),
    });
  }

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

  useEffect(() => {
    if (
      customerAssetsStatus === 'error' &&
      customerAssetsError &&
      'response' in customerAssetsError &&
      (customerAssetsError as AxiosError).response?.status !== 404
    ) {
      openNotificationWithIcon(
        'error',
        'Asset List',
        'Failed to fetch asset list. Please try again.'
      );
    }
  }, [customerAssetsStatus]);

  return (
    <>
      {contextHolder}
      <Col span={24}>
        <Card
          title={AssetListCardTitle(user.name)}
          className="h-full asset-list-card"
        >
          <div className="flex justify-start items-center pt-3 gap-4 h-auto">
            <div className="flex gap-2 justify-start items-center">
              {multipleFilters &&
                multipleFilters.map((filter) => {
                  return (
                    <Button
                      type="link"
                      key={filter.searchKey}
                      className="border border-ncr-brand-dark-teal rounded-lg hover:border-ncr-brand-dark-teal"
                    >
                      <span className="capitalize text-sm">
                        {filterMap.get(filter.searchKey)}:
                      </span>
                      <span className="pl-2 capitalize font-semibold">
                        {filterValue(filter.searchKey, filter.searchValue)}
                      </span>
                      <CloseCircleOutlined
                        onClick={() =>
                          handleClearSingleFilter(filter.searchKey)
                        }
                      />
                    </Button>
                  );
                })}
            </div>
            <div className="flex gap-2 self-center">
              {multipleFilters && multipleFilters.length > 1 && (
                <Button type="primary" onClick={handleClearAll}>
                  <span className="capitalize font-semibold text-xs">
                    Clear All
                  </span>
                  <CloseCircleOutlined onClick={() => handleClearAll()} />
                </Button>
              )}
            </div>
          </div>
          <br />
          <div className="asset-list-map-table-wrapper pt-3">
            <Table
              columns={columns}
              rowKey={(record) => record.assetId!}
              dataSource={
                customerAssetsStatus === 'error' ? [] : customerAssets?.data
              }
              onChange={handlePageChange}
              loading={{ indicator: <Loader />, spinning: isPending }}
              size="large"
              pagination={{
                defaultPageSize,
                current: page + 1,
                pageSize,
                total: Number(customerAssets?.headers['x-total-count']),
                pageSizeOptions: ['20', '50', '100'],
                showSizeChanger: {
                  showSearch: false,
                },
                hideOnSinglePage: false,
              }}
              getPopupContainer={() =>
                document.querySelector(
                  '.asset-list-map-table-wrapper'
                ) as HTMLElement
              }
            />
          </div>
          {customerAssets?.headers['x-total-count'] && (
            <>
              <AssetMapExport
                multipleFilters={multipleFilters}
                sortBy={sortBy}
                sortOrder={sortOrder}
                openNotificationWithIcon={openNotificationWithIcon}
              />
              <p className="results-counter">
                Total: {customerAssets?.headers['x-total-count']} assets
              </p>
            </>
          )}
        </Card>
      </Col>
      <Modal
        key={serviceTagUpdate?.assetId}
        title={<span className="text-base">Service Tag Update</span>}
        open={serviceTagUpdate !== null}
        onOk={() =>
          canUpdateServiceTag()
            ? handleUpdateServiceTag()
            : handleOkServiceTag()
        }
        confirmLoading={
          serviceTagValidateFetch ||
          updateServiceTagMutation.status === 'pending'
        }
        okText={canUpdateServiceTag() ? 'Confirm Update' : 'Proceed'}
        onCancel={() => handleCancelServiceTag()}
        closeIcon={<CloseCircleOutlined className="text-ncr-brand-dark-teal" />}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">
          <Alert
            message="Assigning a Service Tag to the selected asset will automatically remove it from any other assets its currently linked to."
            type="info"
            showIcon
            banner
            className="my-8 text-ncr-brand-dark-teal service-tag-alert"
          />
          <Form.Item style={{ margin: '-5px' }}>
            <label htmlFor="service-tag">Service Tag</label>
            <Input
              id="service-tag"
              defaultValue={serviceTagUpdate?.serviceTag}
              autoFocus
              className="mt-3 w-full"
              onChange={(e) => handleServiceTagValueChange(e.target.value)}
              status={serviceTagError ? 'error' : ''}
            />
            {serviceTagError && (
              <span className="text-red-500 text-sm">{serviceTagError}</span>
            )}
            {serviceTagValidateFetch && (
              <div className="flex gap-2 text-ncr-brand-dark-teal">
                <Spin /> Validating Input...
              </div>
            )}
            {canUpdateServiceTag() && (
              <div className="flex flex-col mt-4 gap-1 text-black font-semibold">
                {serviceTagUpdate?.validateMessage?.map((element, index) => (
                  <span key={index}>{element}</span>
                ))}
              </div>
            )}
            {!canUpdateServiceTag() && (
              <div className="flex flex-col mt-4 gap-1 text-red-500 font-semibold">
                <span>{serviceTagUpdate?.validateMessage}</span>
              </div>
            )}
          </Form.Item>
          {/* {serviceTagValidation && (
            <div className="mt-4">
              <span className="text-ncr-brand-dark-teal">
                <CheckCircleFilled className="text-lg" />{' '}
                {serviceTagValidation.message}
              </span>
            </div>
          )} */}
          {canUpdateServiceTag() && (
            <Form.Item style={{ margin: '-5px', marginTop: '20px' }}>
              <label htmlFor="service-tag-note">Note:</label>
              <Input.TextArea
                rows={4}
                id="service-tag-note"
                className="mt-3 w-full"
                onChange={(e) =>
                  handleServiceTagValueNoteChange(e.target.value)
                }
              />
            </Form.Item>
          )}
        </div>
      </Modal>
      <Modal
        key={siteNameUpdate?.assetId}
        title={<span className="text-base">Site Name Update</span>}
        open={siteNameUpdate !== null}
        onOk={() =>
          canUpdateSiteName() ? handleUpdateSiteName() : handleOkSiteName()
        }
        confirmLoading={
          siteNameValidateFetch || updateSiteNameMutation.status === 'pending'
        }
        okText={canUpdateSiteName() ? 'Confirm Update' : 'Proceed'}
        onCancel={() => handleCancelSiteName()}
        closeIcon={<CloseCircleOutlined className="text-ncr-brand-dark-teal" />}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">
          <Alert
            message="Site Name for all assets with the same Site Id will be updated if you confirm this action"
            type="info"
            showIcon
            banner
            className="my-8 text-ncr-brand-dark-teal site-name-alert"
          />
          <Form.Item style={{ margin: '-5px' }}>
            <label htmlFor="site-name">Site Name</label>
            <Input
              id="site-name"
              defaultValue={siteNameUpdate?.siteName}
              autoFocus
              className="mt-3 w-full"
              onChange={(e) => handleSiteNameValueChange(e.target.value)}
              status={siteNameError ? 'error' : ''}
            />
            {siteNameError && (
              <span className="text-red-500 text-sm">{siteNameError}</span>
            )}
            {siteNameValidateFetch && (
              <div className="flex gap-2 text-ncr-brand-dark-teal">
                <Spin /> Validating Input...
              </div>
            )}
            {canUpdateSiteName() && (
              <div className="flex flex-col mt-4 gap-1 text-black font-semibold">
                {siteNameUpdate?.validateMessage?.map((element, index) => (
                  <span key={index}>{element}</span>
                ))}
              </div>
            )}
            {!canUpdateSiteName() && (
              <div className="flex flex-col mt-4 gap-1 text-red-500 font-semibold">
                <span>{siteNameUpdate?.validateMessage}</span>
              </div>
            )}
          </Form.Item>
          {/* {serviceTagValidation && (
            <div className="mt-4">
              <span className="text-ncr-brand-dark-teal">
                <CheckCircleFilled className="text-lg" />{' '}
                {serviceTagValidation.message}
              </span>
            </div>
          )} */}
          {canUpdateSiteName() && (
            <Form.Item style={{ margin: '-5px', marginTop: '20px' }}>
              <label htmlFor="site-name-note">Note:</label>
              <Input.TextArea
                rows={4}
                id="site-name-note"
                className="mt-3 w-full"
                onChange={(e) => handleSiteNameValueNoteChange(e.target.value)}
              />
            </Form.Item>
          )}
        </div>
      </Modal>
    </>
  );
};

export default NCRAssetList;
