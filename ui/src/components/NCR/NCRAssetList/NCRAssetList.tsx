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
} from 'antd';
import { ColumnsType } from 'antd/es/table';

import { filterMap } from './AssetListFilterNameConstants';
import AssetMapExport from './AssetMapExport';
import TableAssetMapColFilters from './TableAssetMapColFilters';
import { ServiceTagZodValidation } from './validations/ServiceTagZodValidation';
import { useUpdateServiceTag } from '../../../hooks/mutations/asset-list/useUpdateServiceTag';
import { useGetAllAssets } from '../../../hooks/queries/asset-list/useGetAllAssets';
import { useValidateServiceTag } from '../../../hooks/queries/asset-list/useValidateServiceTag';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { AssetType } from '../../../models/AssetType';
import './NCRAssetList.scss';
import { NotificationType, updateServiceTagType } from '../../../utils/types';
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
  const [api, contextHolder] = notification.useNotification();
  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
      duration: 20,
    });
  };
  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);

  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  const user = JSON.parse(localStorage.getItem('user') as string);

  const [serviceTagUpdate, setServiceTagUpdate] = useState<{
    assetId: string;
    serviceTag: string;
  } | null>(null);

  const [updateServiceTagPayload, setUpdateServiceTagPayload] =
    useState<updateServiceTagType | null>(null);

  const [serviceTagError, setServiceTagError] = useState('');

  const {
    data: customerAssets,
    isPending,
    refetch,
  } = useGetAllAssets(page, pageSize, multipleFilters, sortBy, sortOrder);

  const {
    data: serviceTagValidation,
    refetch: serviceTagValidationRefetch,
    isFetching: serviceTagValidateFetch,
  } = useValidateServiceTag(
    serviceTagUpdate?.assetId || '',
    serviceTagUpdate?.serviceTag || ''
  );

  const updateServiceTagMutation = useUpdateServiceTag();

  const tableRefresh = () => {
    setPage(0);
    setPageSize(10);
  };

  const handlePageChange = (pagination: any) => {
    setSiteNameUpdate(null);
    setServiceTagUpdate(null);
    setUpdateServiceTagPayload(null);
    setUpdateSiteNamePayload(null);
    setServiceTagError('');
    setSiteNameError('');
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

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
    });
  };

  const handleOkServiceTag = async () => {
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
      if (serviceTagValidation?.serviceTagUpdateRequestType) {
        openNotificationWithIcon(
          'info',
          'Service Tag Input Validation',
          serviceTagValidation.message
        );
        setUpdateServiceTagPayload({
          assetId: serviceTagUpdate?.assetId || '',
          newServiceTagValue: serviceTagUpdate?.serviceTag || '',
          serviceTagUpdateRequestType:
            serviceTagValidation.serviceTagUpdateRequestType,
          note: '',
        });
      }
    }
  }, [serviceTagValidateFetch]);

  const handleCancelServiceTag = () => {
    setServiceTagUpdate(null);
    setServiceTagError('');
  };

  const handleServiceTagValueChange = (value: string) => {
    if (serviceTagUpdate) {
      setServiceTagUpdate((prev) =>
        prev ? { ...prev, serviceTag: value } : null
      );
    }
  };

  const handleServiceTagValueNoteChange = (value: string) => {
    if (setUpdateServiceTagPayload) {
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
    if (serviceTagValidation?.serviceTagUpdateRequestType) {
      const updateResponse = await updateServiceTagMutation.mutateAsync(
        updateServiceTagPayload
      );
      if (updateResponse.status === 200) {
        openNotificationWithIcon(
          'success',
          'Service Tag Update',
          'Service Tag updated successfully.'
        );
        setServiceTagUpdate(null);
        setServiceTagError('');
        refetch();
        setUpdateServiceTagPayload(null);
        tableRefresh();
      } else {
        openNotificationWithIcon(
          'error',
          'Service Tag Update',
          'Failed to update Service Tag.'
        );
      }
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
      render: (_, record: AssetType) => {
        return record.serviceTag &&
          record.assetId !== serviceTagUpdate?.assetId ? (
          <div className="flex items-center gap-2 group">
            <span className="text-sm self-center w-3/4">
              {record.serviceTag}
            </span>
            <FormOutlined
              onClick={() => handleServiceTageEdit(record)}
              className="self-center text-ncr-brand-dark-teal text-base font-extrabold hidden group-hover:inline"
            />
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
                        {filter.searchKey === 'entitlement'
                          ? filter.searchValue === 'true'
                            ? 'Entitled'
                            : 'Not Entitled'
                          : filter.searchValue}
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
<<<<<<< Updated upstream
          <Table
            columns={columns}
            rowKey={(record) => record.assetId!}
            dataSource={!isPending ? customerAssets?.data : []}
            onChange={handlePageChange}
            loading={{ indicator: <Loader />, spinning: isPending }}
            pagination={{
              defaultPageSize: 10,
              current: page + 1,
              pageSize,
              total: Number(customerAssets?.headers['x-total-count']),
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: {
                showSearch: false,
              },
              hideOnSinglePage: false,
            }}
            scroll={{ y: '100%' }}
            style={{ minHeight: '700px' }}
            tableLayout="fixed"
            size="middle"
          />
          <AssetMapExport
            multipleFilters={multipleFilters}
            sortBy={sortBy}
            sortOrder={sortOrder}
          />
          <p className="results-counter">
            Total: {customerAssets?.headers['x-total-count']} assets
          </p>
=======
          <div className="asset-list-map-table-wrapper pt-3">
            <Table
              columns={columns}
              rowKey={(record) => record.assetId!}
              dataSource={customerAssets?.data}
              onChange={handlePageChange}
              loading={{ indicator: <Loader />, spinning: isPending }}
              size="large"
              pagination={{
                defaultPageSize: 10,
                current: page + 1,
                pageSize,
                total: Number(customerAssets?.headers['x-total-count']),
                pageSizeOptions: ['10', '20', '50', '100'],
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
              />

              <p className="results-counter">
                Total: {customerAssets?.headers['x-total-count']} assets
              </p>
            </>
          )}
>>>>>>> Stashed changes
        </Card>
      </Col>
      <Modal
        key={serviceTagUpdate?.assetId}
        title={<span className="text-base">Serivice Tag Update</span>}
        open={serviceTagUpdate !== null}
        onOk={() =>
          serviceTagValidation?.serviceTagUpdateRequestType
            ? handleUpdateServiceTag()
            : handleOkServiceTag()
        }
        okText={
          serviceTagValidation?.serviceTagUpdateRequestType
            ? 'Confirm Update'
            : 'Proceed'
        }
        onCancel={() => handleCancelServiceTag()}
        closeIcon={<CloseCircleOutlined className="text-ncr-brand-dark-teal" />}
      >
        <div className="mt-4 ml-1 mb-20">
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
          </Form.Item>
          {/* {serviceTagValidation && (
            <div className="mt-4">
              <span className="text-ncr-brand-dark-teal">
                <CheckCircleFilled className="text-lg" />{' '}
                {serviceTagValidation.message}
              </span>
            </div>
          )} */}
          {serviceTagValidation?.serviceTagUpdateRequestType && (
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
    </>
  );
};

export default NCRAssetList;
