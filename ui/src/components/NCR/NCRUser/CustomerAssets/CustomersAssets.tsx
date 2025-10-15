/* eslint-disable react/no-array-index-key */
/* eslint-disable no-nested-ternary */
/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-underscore-dangle */
import React, { useEffect, useState } from 'react';

import {
  CheckCircleFilled,
  CloseCircleFilled,
  CloseCircleOutlined,
} from '@ant-design/icons';
import { Col, Button, Table, Card, notification, Space } from 'antd';
import { ColumnsType } from 'antd/es/table';
import { AxiosError } from 'axios';
import { useNavigate } from 'react-router-dom';

import { useUserPreferences } from '../../../../Context/UserPreferencesProvider';
import { useGetAllAssets } from '../../../../hooks/queries/asset-list/useGetAllAssets';
import useAuth from '../../../../hooks/useAuth';
import { useMultipleFilters } from '../../../../hooks/useMultipleFilters';
import { AssetType } from '../../../../models/AssetType';
import { NotificationType } from '../../../../utils/types';
import TableCustomSorter from '../../../comman/TableCustomSorter';
import Loader from '../../../Loader/Loader';
import {
  filterMap,
  filterValue,
} from '../../NCRAssetList/AssetListFilterNameConstants';
import AssetMapExport from '../../NCRAssetList/AssetMapExport';
import TableAssetMapColFilters from '../../NCRAssetList/TableAssetMapColFilters';

const AssetListCardTitle = () => {
  return (
    <div className="flex justify-between items-center">
      <h2>Asset List</h2>
    </div>
  );
};

const NCRUserAssets = () => {
  const navigate = useNavigate();
  const { auth, _ } = useAuth();

  const [api, contextHolder] = notification.useNotification();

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

  const {
    data: customerAssets,
    isPending,
    refetch,
    status: customerAssetsStatus,
    error: customerAssetsError,
  } = useGetAllAssets(page, pageSize, multipleFilters, sortBy, sortOrder);

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

  const handlePageChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  useEffect(() => {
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

  const columns: ColumnsType<AssetType> = [
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('address')}>
          <TableCustomSorter
            title="Address Line 1"
            sortOrder={sortOrder}
            column="address"
            sortBy={sortBy}
          />
        </div>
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
      render: (text, record) => (
        <div style={{ wordWrap: 'break-word', wordBreak: 'break-word' }}>
          {text}
        </div>
      ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('address')}>
          <TableCustomSorter
            title="Address Line 2"
            sortOrder={sortOrder}
            column="address"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `addressLine2`,
      dataIndex: `addressLine2`,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'address',
          'Address Line 2',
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
        <div role="button" tabIndex={0} onClick={() => handleSort('ncrSiteId')}>
          <TableCustomSorter
            title="Site Number"
            sortOrder={sortOrder}
            column="ncrSiteId"
            sortBy={sortBy}
          />
        </div>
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
      render: (text, record) => (
        <div style={{ wordWrap: 'break-word', wordBreak: 'break-word' }}>
          {text}
        </div>
      ),
    },
    {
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
      render: (text, record: AssetType) => {
        return (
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
      render: (text, record: AssetType) => {
        return (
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

  useEffect(() => {
    const customerNbr = localStorage.getItem('customerNbr') || '';
    setMultipleFilters((prevState) => {
      if (customerNbr !== '') {
        return prevState
          ? [
              ...prevState,
              { searchKey: 'customerNbr', searchValue: customerNbr },
            ]
          : [{ searchKey: 'customerNbr', searchValue: customerNbr }];
      }
      if (customerNbr === '' && prevState) {
        const updatedFilters = prevState?.filter(
          (record) => record.searchKey !== 'customerNbr'
        );
        return updatedFilters.length > 0 ? updatedFilters : null;
      }
      return prevState;
    });
  }, [localStorage.getItem('customerNbr')]);

  return (
    <>
      {contextHolder}
      <Col span={24}>
        <Card title={AssetListCardTitle()} className="h-full asset-list-card">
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
    </>
  );
};

export default NCRUserAssets;
