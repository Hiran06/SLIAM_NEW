import React, { useEffect, useState } from 'react';

import {
  CheckCircleFilled,
  CloseCircleFilled,
  ExclamationCircleFilled,
  FormOutlined,
  InfoCircleFilled,
} from '@ant-design/icons';
import {
  Col,
  Button,
  Card,
  Space,
  Tooltip,
  Modal,
  Alert,
  Form,
  Input,
  Spin,
} from 'antd';
import { ColumnsType } from 'antd/es/table';
import { AxiosError } from 'axios';
import { useLocation, useNavigate } from 'react-router-dom';

import { useGetAllAssets } from '../../../../hooks/queries/asset-list/useGetAllAssets';
import { useMultipleFilters } from '../../../../hooks/useMultipleFilters';
import { useNotificationWithIcon } from '../../../../hooks/useNotificationWithIcon';
import { useTableState } from '../../../../hooks/useTableState';
import useServiceTagUpdate from '../../../../hooks/useServiceTagUpdate';
import useSiteNameUpdate from '../../../../hooks/useSiteNameUpdate';
import { AssetType } from '../../../../models/AssetType';
import { EntitlementType } from '../../../../utils/types';
import GenericTable, { sortableTitle } from '../../../comman/GenericTable';
import {
  filterMap,
  filterValue,
} from '../../NCRAssetList/AssetListFilterNameConstants';
import AssetMapExport from '../../NCRAssetList/AssetMapExport';
import TableAssetMapColFilters from '../../NCRAssetList/TableAssetMapColFilters';

const AssetListCardTitle = (customerName: string, customerNbr: string) => {
  if (customerName && customerNbr) {
    return (
      <div className="flex justify-start gap-3 items-center text-3xl font-normal">
        <span className="">{customerName}</span>
        <span className="font-light">({customerNbr})</span>
        <span>-</span>
        <span>Asset List</span>
      </div>
    );
  }
  return (
    <div className="flex justify-start gap-3 items-center text-3xl font-normal">
      <span>Asset List</span>
    </div>
  );
};

const NCRUserAssets = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { state } = location;
  const { customerId, customerNbr, customerName } = state || {};

  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  // Initialize multipleFilters with customerNbr if it exists

  const initialFilters = customerNbr
    ? [{ searchKey: 'customerNbr', searchValue: customerNbr }]
    : [];

  // Set initial filters when the hook is first called
  React.useMemo(() => {
    if (
      customerId &&
      customerNbr &&
      (!multipleFilters || multipleFilters.length === 0)
    ) {
      setMultipleFilters(initialFilters);
    }
  }, [customerId, customerNbr, multipleFilters, setMultipleFilters]);

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const {
    data: customerAssets,
    isPending,
    refetch,
    status: customerAssetsStatus,
    error: customerAssetsError,
  } = useGetAllAssets(page, pageSize, multipleFilters, sortBy, sortOrder);

  useEffect(() => {
    tableState.tableRefresh();
    refetch();
  }, [multipleFilters]);

  const handleSort = (column: string) => {
    tableState.handleSort(column);
  };

  const {
    handleServiceTageEdit,
    handleOkServiceTag,
    handleCancelServiceTag,
    handleServiceTagValueChange,
    handleServiceTagValueNoteChange,
    handleUpdateServiceTag,
    resetServiceTag,
    canUpdateServiceTag,
    serviceTagUpdate,
    serviceTagValidateFetch,
    updateServiceTagMutation,
    serviceTagError,
    serviceTagNoteError,
    serviceTagContextHolder,
  } = useServiceTagUpdate(
    customerAssets?.data,
    tableState.tableRefresh,
    refetch
  );

  const {
    handleSiteNameEdit,
    handleOkSiteName,
    handleCancelSiteName,
    handleSiteNameValueChange,
    handleSiteNameValueNoteChange,
    handleUpdateSiteName,
    resetSiteName,
    canUpdateSiteName,
    siteNameUpdate,
    siteNameValidateFetch,
    updateSiteNameMutation,
    siteNameError,
    siteNameNoteError,
    siteNameContextHolder,
  } = useSiteNameUpdate(customerAssets?.data, tableState.tableRefresh, refetch);

  const handlePageChange = (pagination: any) => {
    resetServiceTag();
    resetSiteName();
    tableState.handlePageChange(pagination);
  };

  const columns: ColumnsType<AssetType> = [
    {
      title: sortableTitle(
        'Address Line 1',
        'address',
        sortBy,
        sortOrder,
        handleSort
      ),
      key: `addressLine1`,
      dataIndex: `addressLine1`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'address',
          'Address Line 1',
          setMultipleFilters,
          multipleFilters
        ),
      render: (text) => <div style={{ whiteSpace: 'nowrap' }}>{text}</div>,
    },
    {
      title: sortableTitle(
        'Address Line 2',
        'addressLine2',
        sortBy,
        sortOrder,
        handleSort
      ),
      key: `addressLine2`,
      dataIndex: `addressLine2`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'addressLine2',
          'Address Line 2',
          setMultipleFilters,
          multipleFilters
        ),
      render: (text) => <div style={{ whiteSpace: 'nowrap' }}>{text}</div>,
    },
    {
      title: sortableTitle(
        'Site Number',
        'ncrSiteId',
        sortBy,
        sortOrder,
        handleSort
      ),
      key: `ncrSiteId`,
      dataIndex: `ncrSiteId`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'ncrSiteId',
          'Site Number',
          setMultipleFilters,
          multipleFilters
        ),
      render: (text) => (
        <div style={{ wordWrap: 'break-word', wordBreak: 'break-word' }}>
          {text}
        </div>
      ),
    },
    {
      title: sortableTitle('City', 'city', sortBy, sortOrder, handleSort),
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
      render: (text) => <div style={{ whiteSpace: 'nowrap' }}>{text}</div>,
    },
    {
      title: sortableTitle('State', 'state', sortBy, sortOrder, handleSort),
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
      title: sortableTitle(
        'Site Name',
        'siteName',
        sortBy,
        sortOrder,
        handleSort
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
          <div className="flex items-center justify-between gap-2 w-full whitespace-pre">
            <span className="text-xs self-center w-3/4">{record.siteName}</span>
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
          <span className="text-xs self-center w-3/4 whitespace-pre">
            {record.siteName}
          </span>
        );
      },
    },
    {
      title: sortableTitle(
        'Serial Number',
        'serialNbr',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Service Tag',
        'serviceTag',
        sortBy,
        sortOrder,
        handleSort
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
          <div className="flex items-center justify-between gap-2 w-full whitespace-pre">
            <span className="text-xs self-center w-3/4">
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
          <span className="text-xs self-center w-3/4 whitespace-pre">
            {record.serviceTag}
          </span>
        );
      },
    },
    {
      title: sortableTitle(
        'PID / Model',
        'productId',
        sortBy,
        sortOrder,
        handleSort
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
      render: (text) => <div style={{ whiteSpace: 'nowrap' }}>{text}</div>,
    },
    {
      title: sortableTitle(
        'Install Date',
        'installedTs',
        sortBy,
        sortOrder,
        handleSort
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
      title: (
        <div className="flex gap-2">
          <span>Service Contracts</span>
          <Tooltip
            placement="top"
            destroyOnHidden
            color="white"
            title={
              <div className="flex flex-col gap-2 text-black">
                <div className="flex gap-2">
                  <CheckCircleFilled className="text-green-700 text-xl" />
                  {EntitlementType.ENTITLED}
                </div>
                <div className="flex gap-2">
                  <CloseCircleFilled className="text-red-500 text-xl" />
                  {EntitlementType.NOT_ENTITLED}
                </div>
                <div className="flex gap-2">
                  <ExclamationCircleFilled className="text-yellow-500 text-xl" />
                  {EntitlementType.REVIEW_ENTITLEMENTS}
                </div>
              </div>
            }
          >
            <InfoCircleFilled className="text-ncr-brand-dark-teal text-base" />
          </Tooltip>
        </div>
      ),
      key: `entitlement`,
      dataIndex: `entitlement`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'entitlement',
          'Service Contracts',
          setMultipleFilters,
          multipleFilters
        ),
      render: (text, record) => {
        return (
          <>
            {record.entitlement === EntitlementType.ENTITLED && (
              <div className="flex justify-center items-center gap-1">
                <Tooltip title={EntitlementType.ENTITLED}>
                  <CheckCircleFilled className="text-green-700 text-xl" />
                </Tooltip>
              </div>
            )}
            {record.entitlement === EntitlementType.NOT_ENTITLED && (
              <div className="flex justify-center items-center gap-1">
                <Tooltip title={EntitlementType.NOT_ENTITLED}>
                  <CloseCircleFilled className="text-red-500 text-xl" />
                </Tooltip>
              </div>
            )}
            {record.entitlement === EntitlementType.REVIEW_ENTITLEMENTS && (
              <div className="flex justify-center items-center gap-1">
                <Tooltip title={EntitlementType.REVIEW_ENTITLEMENTS}>
                  <ExclamationCircleFilled className="text-yellow-500 text-xl" />
                </Tooltip>
              </div>
            )}
          </>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (text, record) => (
        <Space size="middle">
          <Button
            type="primary"
            size="small"
            onClick={() => navigate(`/ncr-user/assets/${record.assetId}`)}
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  if (!customerNbr) {
    columns.splice(3, 0, {
      title: sortableTitle(
        'Customer Nbr',
        'customerNbr',
        sortBy,
        sortOrder,
        handleSort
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
      {serviceTagContextHolder}
      {siteNameContextHolder}
      <div className="flex flex-col mb-6 mt-4">
        {AssetListCardTitle(customerName, customerNbr)}
      </div>
      <div className="bg-white px-4 py-1 rounded-xl">
        <GenericTable<AssetType>
          columns={columns}
          dataSource={
            customerAssetsStatus === 'error' ? [] : customerAssets?.data
          }
          rowKey={(record) => record.assetId!}
          totalCount={Number(customerAssets?.headers['x-total-count'])}
          loading={isPending}
          page={page}
          pageSize={pageSize}
          defaultPageSize={defaultPageSize}
          onPageChange={handlePageChange}
          sortBy={sortBy}
          sortOrder={sortOrder}
          onSort={handleSort}
          popupContainerSelector=".asset-list-map-table-wrapper"
          filterChips={{
            multipleFilters:
              multipleFilters?.filter(
                (f) => !(f.searchKey === 'customerNbr' && customerNbr)
              ) || null,
            onClearFilter: handleClearSingleFilter,
            onClearAll: handleClearAll,
            formatLabel: (key) => filterMap.get(key),
            formatValue: filterValue,
          }}
          footer={
            customerAssets?.headers['x-total-count'] ? (
              <AssetMapExport
                multipleFilters={multipleFilters}
                sortBy={sortBy}
                sortOrder={sortOrder}
                totalCount={Number(
                  customerAssets?.headers['x-total-count'] || 0
                )}
              />
            ) : undefined
          }
          scroll={{ x: true }}
        />
      </div>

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
        keyboard={false}
        closeIcon={false}
        mask={{ closable: false }}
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
              <span className="text-red-500 text-xs">{serviceTagError}</span>
            )}
            {serviceTagValidateFetch && (
              <div className="flex gap-2 text-ncr-brand-dark-teal">
                <Spin /> Validating Input...
              </div>
            )}
            {canUpdateServiceTag() && (
              <div className="flex flex-col mt-4 gap-1 text-black text-xs font-semibold">
                {serviceTagUpdate?.validateMessage?.map((element) => (
                  <span key={element}>{element}</span>
                ))}
              </div>
            )}
            {!canUpdateServiceTag() && (
              <div className="flex flex-col mt-4 gap-1 text-red-500 text-xs font-semibold">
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
                placeholder="add a note"
                onChange={(e) =>
                  handleServiceTagValueNoteChange(e.target.value)
                }
              />

              <span
                className={
                  serviceTagNoteError
                    ? `text-red-500 text-xs`
                    : `text-black text-xs`
                }
              >
                Note is required to update the Service Tag.
              </span>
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
        keyboard={false}
        closeIcon={false}
        mask={{ closable: false }}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">
          <Alert
            title="Site Name for all assets with the same Site Id will be updated if you confirm this action"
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
              <span className="text-red-500 text-xs">{siteNameError}</span>
            )}
            {siteNameValidateFetch && (
              <div className="flex gap-2 text-ncr-brand-dark-teal">
                <Spin /> Validating Input...
              </div>
            )}
            {canUpdateSiteName() && (
              <div className="flex flex-col mt-4 gap-1 text-black font-semibold text-xs">
                {siteNameUpdate?.validateMessage?.map((element) => (
                  <span key={element}>{element}</span>
                ))}
              </div>
            )}
            {!canUpdateSiteName() && (
              <div className="flex flex-col mt-4 gap-1 text-red-500 font-semibold text-xs">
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
                placeholder="add a note"
                className="mt-3 w-full"
                onChange={(e) => handleSiteNameValueNoteChange(e.target.value)}
              />

              <span
                className={
                  siteNameNoteError
                    ? `text-red-500 text-xs`
                    : `text-black text-xs`
                }
              >
                Note is required to update the Site Name.
              </span>
            </Form.Item>
          )}
        </div>
      </Modal>
    </>
  );
};

export default NCRUserAssets;
