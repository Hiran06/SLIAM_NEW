import { type } from 'os';

import React, { useState, useEffect } from 'react';

import { ClockCircleOutlined, FormOutlined } from '@ant-design/icons';
import {
  Card,
  Col,
  Collapse,
  List,
  Row,
  Table,
  TablePaginationConfig,
  Tag,
  Timeline,
} from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useQuery } from 'react-query';

import AssetService from '../../APIServices/AssetService';
import useAxiosPrivate from '../../hooks/useAxiosPrivate';
import { AssetMoveHistoryType } from '../../models/AssetMoveHistoryType';
import { AssetType } from '../../models/AssetType';
import { CustomerType } from '../../models/CustomerType';
import { AssetHistoryType } from '../../models/HistoryAsset';
import { SiteType } from '../../models/SiteType';
import { convertDate } from '../../utils/ConvertDate';

interface AssetActionHistoryProps {
  singleAsset?: any;
  tab?: string;
}

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  currentTableData: AssetType;
  pastTableData: AssetMoveHistoryType[];
  columnParams?: ColumnsType<SiteType>;
}

type ActionType = {
  actionOwner: string;
  customer: CustomerType;
  historyStateId: string;
  retired: boolean;
  services: string[];
  site: SiteType;
  softwareKeyId: string;
  status: string;
  updatedAt: string;
  locationUpdated: boolean;
  contractUpdated: boolean;
  ownerUpdated: boolean;
  serviceUpdated: boolean;
};

const { Panel } = Collapse;

const AssetActionHistory: React.FC<AssetActionHistoryProps> = ({
  singleAsset,
  tab,
}) => {
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(5);

  const { data: assetHistory, isLoading } = useQuery(
    ['assetHistory', page, pageSize, singleAsset],
    () => AssetService.getAssetHistory(singleAsset.id, page, pageSize)
  );

  const tableChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

  const onChange = (key: string | string[]) => {
    console.log(key);
  };

  function formatDateTime(dateTimeString: any) {
    const dateTime = new Date(dateTimeString);

    const month = String(dateTime.getMonth() + 1).padStart(2, '0');
    const day = String(dateTime.getDate()).padStart(2, '0');
    const year = dateTime.getFullYear();
    const time = dateTime.toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    });

    const formattedDate = `${month}/${day}/${year}`;
    const sortableTime = dateTime.getTime();

    return { date: formattedDate, sortableTime, time };
  }

  const columns: ColumnsType<ActionType> = [
    {
      title: 'Action Owner',
      dataIndex: 'actionOwner',
      key: 'actionOwner',
    },
    {
      title: 'Contract Update',
      dataIndex: 'contractUpdated',
      key: 'contractUpdated',
      render: (text, { contractUpdated }) => {
        let color = 'green';
        if (contractUpdated === true) {
          color = 'purple';
          text = 'Contract Updated';
        } else {
          color = 'default';
          text = '-';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Location Update',
      dataIndex: 'locationUpdated',
      key: 'locationUpdated',
      render: (text, { locationUpdated }) => {
        let color = 'green';
        if (locationUpdated === true) {
          color = 'purple';
          text = 'Auto Moved';
        } else {
          color = 'default';
          text = '-';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Owner Update',
      dataIndex: 'ownerUpdated',
      key: 'ownerUpdated',
      render: (text, { ownerUpdated }) => {
        let color = 'green';
        if (ownerUpdated === true) {
          color = 'purple';
          text = 'Owner Updated';
        } else {
          color = 'default';
          text = '-';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Entitlement Update',
      dataIndex: 'serviceUpdated',
      key: 'serviceUpdated',
      render: (text, { serviceUpdated }) => {
        let color = 'green';
        if (serviceUpdated) {
          color = 'purple';
          text = 'Entitlement Updated';
        } else {
          color = 'default';
          text = '-';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        // if (status === 'PendingApproval') {
        //   color = 'yellow';
        //   text = 'Pending Approval';
        // }
        if (status === 'serviceChange') {
          color = 'green';
        }
        if (status === 'Initialized') {
          color = 'blue';
        }
        return (
          <Tag
            color={color}
            key={status}
            style={{ textTransform: 'capitalize' }}
          >
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      sortDirections: ['descend', 'ascend'],
      render: (time: any) => {
        const formattedDateTime = formatDateTime(time);
        return formattedDateTime.date;
      },
      sorter: (a: any, b: any) => a.updatedAt! - b.updatedAt!,
    },
  ];

  // const historyChanges = (historyChangesObject: any) => {
  //   // search through object and return the key that has a value of true and return list item
  //   const historyChangesArray = Object.keys(historyChangesObject).map((key) => {
  //     if (historyChangesObject[key] === false) {
  //       return <li key={key}>{key}</li>;
  //     }
  //   });
  //   return historyChangesArray;
  // };

  const historyStatus = (status: any) => {
    if (status === 'Initialized') {
      return (
        <Timeline.Item>
          <strong>Status:</strong> <Tag color="green"> Asset Initialized</Tag>
        </Timeline.Item>
      );
    }
    // if (status === 'PendingApproval') {
    //   return (
    //     <Timeline.Item>
    //       <strong>Status:</strong> <Tag color="yellow">Pending Approval</Tag>
    //     </Timeline.Item>
    //   );
    // }
    if (status === 'Rejected') {
      return (
        <Timeline.Item>
          <strong>Status:</strong> <Tag color="volcano">Rejected</Tag>
        </Timeline.Item>
      );
    }
    if (status === 'Updated') {
      return (
        <Timeline.Item>
          <strong>Status:</strong> <Tag color="blue">Updated</Tag>
        </Timeline.Item>
      );
    }
  };

  return (
    <Row>
      <Col span={24}>
        <Card title="Asset History">
          <List
            className="added-services"
            loading={isLoading}
            pagination={{
              defaultPageSize: 5,
              total: Number(assetHistory?.headers['x-total-count']),
              pageSizeOptions: ['5', '10', '25', '50'],
              showSizeChanger: true,
              onChange: (pageList: any, pageSizeList: any) => {
                setPage(pageList - 1);
                setPageSize(pageSizeList);
              },
              hideOnSinglePage:
                Number(assetHistory?.headers['x-total-count']) <= pageSize,
            }}
          >
            {assetHistory?.data.map((historyItem: AssetHistoryType) => (
              <Timeline
                className="status-list snaps"
                mode="alternate"
                key={historyItem.historyStateId}
              >
                {historyStatus(historyItem.status)}
                {/* {historyItem.atDestination && (
                              <Timeline.Item>
                                <strong>At Destination:</strong>{' '}
                                <Tag color="green">Yes</Tag>
                              </Timeline.Item>
                            )} */}

                {historyItem.contractUpdated && (
                  <Timeline.Item>
                    <strong>Contract Updated: </strong>{' '}
                    <Tag color="green">Yes</Tag>
                  </Timeline.Item>
                )}
                {historyItem.locationUpdated && (
                  <Timeline.Item>
                    <span>
                      <strong>Location Updated: </strong>{' '}
                      <Tag color="green">Yes</Tag>
                      {!historyItem.autoUpdated ? (
                        <Tag color="blue">Auto Updated</Tag>
                      ) : (
                        <Tag color="purple">Manual</Tag>
                      )}
                    </span>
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
                  </Timeline.Item>
                )}
                {historyItem.ownerUpdated && (
                  <Timeline.Item>
                    <strong>Owner Updated:</strong> <Tag color="green">Yes</Tag>
                    <p>
                      {' '}
                      <span>
                        <strong>Customer Nbr: </strong>
                        {historyItem.customer?.customerNbr}
                      </span>
                    </p>
                  </Timeline.Item>
                )}

                {historyItem.serviceUpdated && (
                  <Timeline.Item>
                    <span>
                      <strong>Entitlement Updated: </strong>{' '}
                      <Tag color="green">Yes</Tag>
                      {historyItem.autoUpdated ? (
                        <Tag color="blue">Auto Updated</Tag>
                      ) : (
                        <Tag color="purple">Manual</Tag>
                      )}
                    </span>
                    <br />
                    <br />
                    <Collapse
                      onChange={onChange}
                      className="service-panel"
                      key={historyItem.historyStateId + historyItem.updatedAt}
                    >
                      <Panel
                        header="Service Updates"
                        key={historyItem.actionOwner.commonName}
                      >
                        <div className="service-history-lists">
                          {historyItem.addedServices.length !== 0 && (
                            <div className="service-list">
                              <List
                                header={<div>Added</div>}
                                className="added-services"
                                bordered
                                dataSource={historyItem.addedServices}
                                renderItem={(item: any) => (
                                  <List.Item>{item}</List.Item>
                                )}
                              />
                            </div>
                          )}
                          {historyItem.removedServices.length !== 0 && (
                            <div className="service-list">
                              <List
                                header={<div>Removed</div>}
                                className="removed-services"
                                bordered
                                dataSource={historyItem.removedServices}
                                renderItem={(item: any) => (
                                  <List.Item>{item}</List.Item>
                                )}
                              />
                            </div>
                          )}
                          {historyItem.services.length !== 0 && (
                            <div className="service-list">
                              <List
                                header={<div>Active</div>}
                                className="current-services"
                                bordered
                                dataSource={historyItem.services}
                                renderItem={(item: any) => (
                                  <List.Item>{item}</List.Item>
                                )}
                              />
                            </div>
                          )}
                        </div>
                      </Panel>
                    </Collapse>
                  </Timeline.Item>
                )}
                {historyItem.retired && (
                  <Timeline.Item>
                    <strong>Retired:</strong> <Tag color="green">Yes</Tag>
                  </Timeline.Item>
                )}
                <Timeline.Item
                  color="#000000d9"
                  dot={<ClockCircleOutlined style={{ fontSize: '16px' }} />}
                >
                  <strong>Date:</strong>{' '}
                  <Tag color="default">
                    {convertDate(historyItem.updatedAt)}
                  </Tag>
                </Timeline.Item>
                <Timeline.Item
                  color="#000000d9"
                  dot={<FormOutlined style={{ fontSize: '16px' }} />}
                >
                  <strong>Updated By:</strong>{' '}
                  <Tag color="default">{historyItem.evolvedBy}</Tag>
                </Timeline.Item>
              </Timeline>
            ))}
          </List>
          {/* <Table
            columns={columns}
            rowKey={(record) => record.historyStateId!}
            dataSource={assetHistory?.data}
            onChange={handleChange}
            loading={isLoading}
            pagination={{
              defaultPageSize: 10,
              total: Number(assetHistory?.headers['x-total-count']),
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
            }}
          /> */}
        </Card>
      </Col>
    </Row>
  );
};

export default AssetActionHistory;
