import React, { useState } from 'react';

import {
  Button,
  Card,
  Col,
  Collapse,
  Divider,
  List,
  Modal,
  Row,
  Spin,
  Table,
  Tag,
  Tooltip,
  notification,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useMutation, useQuery, useQueryClient } from 'react-query';

import AssetService from '../../APIServices/AssetService';
import ContractService from '../../APIServices/ContractService';
import { AssetMoveHistoryType } from '../../models/AssetMoveHistoryType';
import { AssetType } from '../../models/AssetType';
import { ServiceType } from '../../models/ServiceType';
import { convertDate } from '../../utils/ConvertDate';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

interface ContractEntitlementsProps {
  singleAsset: AssetType;
}
const { Panel } = Collapse;

const AssetEntitlements: React.FC<ContractEntitlementsProps> = ({
  singleAsset,
}) => {
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [revertModal, setRevertModal] = useState(false);
  const [revertModalData, setRevertModalData] = useState(false);
  const [snapshotId, setSnapshotId] = useState('');
  const [dateId, setDateId] = useState('');
  const [filters, setFilters] = useState('serviceUpdated=true');
  const [api, contextHolder] = notification.useNotification();
  const queryClient = useQueryClient();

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

  const columns: ColumnsType<ServiceType> = [
    {
      title: 'Entitlements Number',
      dataIndex: 'serviceNbr',
      key: 'serviceNbr',
    },
    {
      title: 'Active',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (
          (record.active === true && record.autoUpdate && !record.removed) ||
          (record.added && record.autoUpdate)
        ) {
          return <Tag color="green">Active</Tag>;
        }
        return <Tag color="default">-</Tag>;
      },
    },
    {
      title: 'Added',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (record.autoUpdate && record.added === true) {
          return <Tag color="blue">Auto Added</Tag>;
        }
        if (!record.autoUpdate && record.added === true) {
          return <Tag color="purple">Manually Added</Tag>;
        }

        return <Tag color="default">-</Tag>;
      },
    },
    {
      title: 'Removed',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (record.autoUpdate && record.removed === true) {
          return (
            <Tag color="red">
              <Tooltip title="Removed">Auto Removed</Tooltip>
            </Tag>
          );
        }

        if (!record.autoUpdate && record.removed === true) {
          return <Tag color="orange">Manually Removed</Tag>;
        }

        return <Tag color="default">-</Tag>;
      },
    },
  ];

  // serviceUpdated flag

  const { data: entitlementsHistory, isLoading: isLoadingEntitlements } =
    useQuery(
      ['currentEntitlements', singleAsset?.id, page, pageSize, filters],
      () =>
        AssetService.getAssetHistory(singleAsset?.id, page, pageSize, filters)
    );

  const onChange = (key: string | string[]) => {
    console.log(key);
  };

  const handleRevert = (id: string, time: string) => {
    setSnapshotId(id);
    setDateId(time);
    setRevertModal(true);
  };

  const setRevertSnapshot = useMutation({
    mutationFn: () => ContractService.restoreSnapshot(snapshotId),
    onSuccess: () => {
      openNotificationWithIcon(
        'success',
        'Success',
        'Contract revert successful'
      );
      setRevertModal(false);
      queryClient.invalidateQueries(['contracts', 'singleContract']);
    },
    onError: () => {
      openNotificationWithIcon('error', 'Failed', 'Contract revert failed');
    },
  });
  return (
    <Row>
      <Col span={24}>
        <Card title="Entitlements" className="h-full snaps">
          <h3>Entitlement Updates</h3>
          <Table
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={singleAsset?.services}
            pagination={false}
            loading={isLoadingEntitlements}
          />
          <br />
          {entitlementsHistory?.data.length >= 1 ? (
            <>
              <Divider />
              <h3>Entitlements History</h3>
              <List
                className="added-services"
                loading={isLoadingEntitlements}
                pagination={{
                  defaultPageSize: 10,
                  total: Number(entitlementsHistory?.headers['x-total-count']),
                  pageSizeOptions: ['10', '20', '50', '100'],
                  showSizeChanger: true,
                  onChange: (pageList: any, pageSizeList: any) => {
                    setPage(pageList - 1);
                    setPageSize(pageSizeList);
                  },
                  hideOnSinglePage:
                    Number(entitlementsHistory?.headers['x-total-count']) <=
                    pageSize,
                }}
              >
                {entitlementsHistory?.data?.map(
                  (entitlements: AssetMoveHistoryType) => (
                    <Collapse
                      onChange={onChange}
                      key={entitlements.historyStateId + entitlements.updatedAt}
                    >
                      <Panel
                        header={`Snapshot - ${convertDate(
                          entitlements.updatedAt
                        )}`}
                        key={entitlements.updatedAt}
                      >
                        <Row>
                          <Col span={24}>
                            <ul className="flex  space-x-4">
                              <li>
                                <strong>Auto Updated:</strong>{' '}
                                {entitlements.autoUpdated ? (
                                  <Tag color="green">Auto Updated</Tag>
                                ) : (
                                  <Tag color="default">-</Tag>
                                )}
                              </li>
                              <li>
                                <strong>Entitlement:</strong>{' '}
                                {entitlements.serviceUpdated ? (
                                  <Tag color="green">Entitlement Updated</Tag>
                                ) : (
                                  <Tag color="default">-</Tag>
                                )}
                              </li>
                              <li>
                                <strong>Contract:</strong>{' '}
                                {entitlements.contractUpdated ? (
                                  <Tag color="green">Contract Updated</Tag>
                                ) : (
                                  <Tag color="default">-</Tag>
                                )}
                              </li>
                            </ul>
                          </Col>
                        </Row>
                        <div className="service-history-lists">
                          {entitlements.addedServices.length !== 0 && (
                            <div className="service-list">
                              <List
                                header={<div>Added</div>}
                                className="added-services"
                                bordered
                                dataSource={entitlements.addedServices}
                                renderItem={(item: any) => (
                                  <List.Item>{item}</List.Item>
                                )}
                              />
                            </div>
                          )}
                          {entitlements.removedServices.length !== 0 && (
                            <div className="service-list">
                              <List
                                header={<div>Removed</div>}
                                className="removed-services"
                                bordered
                                dataSource={entitlements.removedServices}
                                renderItem={(item: any) => (
                                  <List.Item>{item}</List.Item>
                                )}
                              />
                            </div>
                          )}
                          {entitlements?.services.length !== 0 && (
                            <div className="service-list">
                              <List
                                header={<div>Active</div>}
                                className="current-services"
                                bordered
                                dataSource={entitlements.services}
                                renderItem={(item: any) => (
                                  <List.Item>{item}</List.Item>
                                )}
                              />
                            </div>
                          )}
                        </div>
                      </Panel>
                    </Collapse>
                  )
                )}
              </List>
            </>
          ) : null}
        </Card>
      </Col>
      <Modal
        title={`Revert Contract to Snapshot: ${dateId}`}
        open={revertModal}
        onCancel={() => setRevertModal(false)}
        footer={[
          <Button key="back" size="large" onClick={() => setRevertModal(false)}>
            Close
          </Button>,
          <Button
            key="accept"
            type="primary"
            size="large"
            onClick={() => setRevertSnapshot}
          >
            Accept
          </Button>,
        ]}
      >
        <p>Are you sure you want to revert this contract to this snapshot?</p>
        {setRevertSnapshot.isLoading && <Spin />}
      </Modal>
    </Row>
  );
};

export default AssetEntitlements;
