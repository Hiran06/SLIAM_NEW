/* eslint-disable react/no-children-prop */
import { useState } from 'react';

import { CaretRightOutlined, ClockCircleOutlined } from '@ant-design/icons';
import {
  Card,
  Col,
  Collapse,
  Empty,
  Row,
  Skeleton,
  Space,
  Table,
  Tag,
  theme,
  Timeline,
} from 'antd';
import { TimelineItemType } from 'antd/lib/timeline/Timeline';

import { useAssetHistory } from '../../hooks/queries/asset-list/useAssetHistory';
import { useUserPreferences } from '../../Context/UserPreferencesProvider';

import { AssetHistoryType } from '../../models/HistoryAsset';

import { convertDate } from '../../utils/ConvertDate';

import Loader from '../Loader/Loader';

const CollapseExpandIcon = ({ isActive }: { isActive?: boolean }) => (
  <CaretRightOutlined rotate={isActive ? 90 : 0} />
);

interface AssetActionHistoryProps {
  singleAsset?: any;
}

const AssetActionHistory = ({ singleAsset }: AssetActionHistoryProps) => {
  const { token } = theme.useToken();
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);

  const { data: assetHistory, isLoading } = useAssetHistory(
    singleAsset?.id,
    page,
    pageSize
  );

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  const historyStatus = (status: string) => {
    if (status === 'Rejected') {
      return {
        content: (
          <Space size="small">
            <strong>Status:</strong> <Tag color="volcano">Rejected</Tag>
          </Space>
        ),
      };
    }
    if (status === 'Updated') {
      return {
        content: (
          <Space size="small">
            <strong>Status:</strong> <Tag color="blue">Updated</Tag>
          </Space>
        ),
      };
    }
    return {
      content: (
        <Space size="small">
          <strong>Status:</strong> <Tag color="green"> Asset Initialized</Tag>
        </Space>
      ),
    };
  };

  const historyContractUpdated = () => {
    return {
      content: (
        <Space size="small">
          <strong>Contract Updated: </strong> <Tag color="green">Yes</Tag>
        </Space>
      ),
    };
  };

  const historyLocationUpdated = (historyItem: AssetHistoryType) => {
    return {
      content: (
        <Space size="small">
          <strong>Location Updated: </strong> <Tag color="green">Yes</Tag>
          {!historyItem.autoUpdated ? (
            <Tag color="blue">Auto Updated</Tag>
          ) : (
            <Tag color="purple">Manual</Tag>
          )}
          {historyItem.site?.ncrSiteId !== undefined ? (
            <p>
              {' '}
              <span>
                <strong>NCR Id: </strong>
                {historyItem.site?.ncrSiteId}
              </span>
              <br />
            </p>
          ) : (
            <p>
              {' '}
              <span>
                <strong>NCR: </strong>
                No Location Information
              </span>
              <br />
            </p>
          )}
        </Space>
      ),
    };
  };

  const historyOwnerUpdated = (historyItem: AssetHistoryType) => {
    return {
      content: (
        <Space size="small">
          <strong>Owner Updated:</strong> <Tag color="green">Yes</Tag>
          <p>
            {' '}
            <span>
              <strong>Customer Nbr: </strong>
              {historyItem.customer?.customerNbr}
            </span>
          </p>
        </Space>
      ),
    };
  };

  const historyServiceUpdated = (historyItem: AssetHistoryType) => {
    return {
      content: (
        <div className="text-left inline-block">
          <Space size="small" className="mb-2">
            <strong>Service Contracts Updated: </strong>{' '}
            <Tag color="green">Yes</Tag>
            {historyItem.autoUpdated ? (
              <Tag color="blue">Auto Updated</Tag>
            ) : (
              <Tag color="purple">Manual</Tag>
            )}
          </Space>
          <Collapse
            bordered={false}
            expandIcon={CollapseExpandIcon}
            style={{ background: token.colorInfoBg }}
            className="service-panel"
            key={historyItem.historyStateId + historyItem.updatedAt}
            items={[
              {
                key: historyItem.historyStateId + historyItem.updatedAt,
                label: 'Service Updates',
                children: (
                  <>
                    <div className="service-history-lists">
                      {historyItem.addedServices.length !== 0 && (
                        <Table
                          size="middle"
                          bordered
                          columns={[
                            {
                              title: 'Added',
                              dataIndex: 'element',
                              key: 'element',
                            },
                          ]}
                          dataSource={historyItem.addedServices.map(
                            (element: string, index: number) => ({
                              id: index,
                              element,
                            })
                          )}
                          pagination={false}
                          rowHoverable={false}
                          rowKey={(record) => record.id}
                        />
                      )}
                      {historyItem.removedServices.length !== 0 && (
                        <Table
                          size="middle"
                          bordered
                          rowKey={(record) => record.id}
                          columns={[
                            {
                              title: 'Removed',
                              dataIndex: 'element',
                              key: 'element',
                            },
                          ]}
                          dataSource={historyItem.removedServices.map(
                            (element: string, index: number) => ({
                              id: index,
                              element,
                            })
                          )}
                          pagination={false}
                          rowHoverable={false}
                        />
                      )}
                      {historyItem.services.length !== 0 && (
                        <Table
                          size="middle"
                          bordered
                          columns={[
                            {
                              title: 'Active',
                              dataIndex: 'element',
                              key: 'element',
                            },
                          ]}
                          dataSource={historyItem.services.map(
                            (element: string, index: number) => ({
                              id: index,
                              element,
                            })
                          )}
                          rowKey={(record) => record.id}
                          pagination={false}
                          rowHoverable={false}
                        />
                      )}
                    </div>
                  </>
                ),
              },
            ]}
          />
        </div>
      ),
    };
  };

  const historyRetired = () => {
    return {
      content: (
        <Space size="small">
          <strong>Retired:</strong> <Tag color="green">Yes</Tag>
        </Space>
      ),
    };
  };

  const generateHistoryTimeline = (
    historyItem: AssetHistoryType
  ): TimelineItemType[] => {
    const items: TimelineItemType[] = [];
    items.push(historyStatus(historyItem.status));
    if (historyItem.contractUpdated) {
      items.push(historyContractUpdated());
    }
    if (historyItem.locationUpdated) {
      items.push(historyLocationUpdated(historyItem));
    }
    if (historyItem.ownerUpdated) {
      items.push(historyOwnerUpdated(historyItem));
    }
    if (historyItem.serviceUpdated) {
      items.push(historyServiceUpdated(historyItem));
    }
    if (historyItem.retired) {
      items.push(historyRetired());
    }

    items.push({
      content: (
        <Space size="small">
          <strong>Updated By:</strong>{' '}
          <Tag color="default">{historyItem.evolvedBy}</Tag>
          <strong>Date:</strong>{' '}
          <Tag color="default">{convertDate(historyItem.updatedAt)}</Tag>
        </Space>
      ),
      icon: <ClockCircleOutlined style={{ fontSize: '24px' }} />,
    });
    return items;
  };

  return (
    <div className="py-4">
      {isLoading ? (
        <Skeleton />
      ) : (
        <>
          <Space
            size="large"
            orientation="vertical"
            className="w-full text-end mb-4"
          >
            <p>
              <strong>Total Asset History Records: </strong>
              {assetHistory?.headers['x-total-count'] || 0}
            </p>
          </Space>
          {assetHistory?.data.length >= 1 && (
            <Table
              size="small"
              rowHoverable={false}
              columns={[
                {
                  title: '',
                  render: (_, record: AssetHistoryType) => (
                    <Timeline
                      className="status-list snaps"
                      mode="alternate"
                      items={generateHistoryTimeline(record)}
                    />
                  ),
                },
              ]}
              dataSource={assetHistory?.data || []}
              showHeader={false}
              rowKey={(record) => record.historyStateId!}
              onChange={handleChange}
              locale={{
                emptyText: <Empty description="No assets" />,
              }}
              className="mt-8"
              pagination={{
                defaultPageSize,
                current: page + 1,
                pageSize,
                total: Number(assetHistory?.headers['x-total-count']),
                pageSizeOptions: ['20', '50', '100'],
                showSizeChanger: {
                  showSearch: false,
                },
                hideOnSinglePage: false,
              }}
            />
          )}
        </>
      )}
    </div>
  );
};

export default AssetActionHistory;
