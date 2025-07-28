/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-underscore-dangle */
import React, { useState } from 'react';

import {
  CheckCircleFilled,
  CloseCircleFilled,
  CloseCircleOutlined,
} from '@ant-design/icons';
import { Col, Button, Table, Card, notification } from 'antd';
import { ColumnsType } from 'antd/es/table';

import AssetMapExport from './AssetMapExport';
import TableAssetMapColFilters from './TableAssetMapColFilters';
import { useGetAllAssets } from '../../../hooks/queries/asset-list/useGetAllAssets';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { AssetType } from '../../../models/AssetType';
import './NCRAssetList.scss';
import { NotificationType } from '../../../utils/types';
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

  const { data: customerAssets, isPending } = useGetAllAssets(
    page,
    pageSize,
    multipleFilters,
    sortBy,
    sortOrder
  );

  const tableRefresh = () => {
    setPage(0);
    setPageSize(10);
  };

  const handlePageChange = (pagination: any) => {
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
      width: 320,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'address',
          'Address',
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
      width: 180,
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
      width: 100,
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
      width: 350,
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
      width: 150,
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
      width: 150,
      filterDropdown: (props) =>
        TableAssetMapColFilters(
          props,
          'serviceTag',
          'Service Tag',
          setMultipleFilters,
          multipleFilters
        ),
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
      width: 170,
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
      width: 140,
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
      align: 'center',
      width: 95,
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
                        {filter.searchKey === 'installedTs' && 'Install Date'}
                        {filter.searchKey === 'productId' && 'ProductID'}
                        {filter.searchKey === 'siteName' && 'Site Name'}
                        {filter.searchKey === 'serialNbr' && 'Serial Number'}
                        {filter.searchKey === 'serviceTag' && 'Service Tag'}
                        {filter.searchKey !== 'installedTs' &&
                          filter.searchKey !== 'productId' &&
                          filter.searchKey !== 'siteName' &&
                          filter.searchKey !== 'serialNbr' &&
                          filter.searchKey !== 'serviceTag' &&
                          filter.searchKey}
                        :
                      </span>
                      <span className="pl-2 capitalize font-semibold">
                        {filter.searchValue === 'false'
                          ? 'Blank'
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
          />
          <AssetMapExport
            multipleFilters={multipleFilters}
            sortBy={sortBy}
            sortOrder={sortOrder}
          />
          <p className="results-counter">
            Total: {customerAssets?.headers['x-total-count']} assets
          </p>
        </Card>
      </Col>
    </>
  );
};

export default NCRAssetList;
