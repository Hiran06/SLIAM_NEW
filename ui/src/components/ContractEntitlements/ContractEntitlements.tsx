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

import ContractService from '../../APIServices/ContractService';
import { ServiceType } from '../../models/ServiceType';
import { convertDate } from '../../utils/ConvertDate';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

interface ContractEntitlementsProps {
  contractId?: string;
  contractServices: any;
}
const { Panel } = Collapse;

const ContractEntitlements: React.FC<ContractEntitlementsProps> = ({
  contractId,
  contractServices,
}) => {
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [revertModal, setRevertModal] = useState(false);
  const [revertModalData, setRevertModalData] = useState(false);
  const [snapshotId, setSnapshotId] = useState('');
  const [dateId, setDateId] = useState('');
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
      title: 'Entitlements Category',
      dataIndex: 'serviceCategory',
      key: 'serviceCategory',
    },
    {
      title: 'Auto Update',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (text) => (
        <Tag color={text ? 'blue' : 'default'}>
          {text ? 'Auto Updated' : '-'}
        </Tag>
      ),
    },
    {
      title: 'Entitlements Status',
      dataIndex: 'active',
      key: 'active',
      render: (text) => (
        <Tag color={text ? 'green' : 'red'}>{text ? 'Active' : 'Inactive'}</Tag>
      ),
    },
  ];

  const { data: entitlementsHistory, isLoading: isLoadingEntitlements } =
    useQuery(['currentEntitlements', contractId], () =>
      ContractService.getContractHistory(contractId!, page, pageSize)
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
        <Card title="Entitlements" className="h-full entitlements-snaps">
          <h3>Current Entitlements</h3>
          <Table
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={contractServices}
            pagination={false}
          />
          {entitlementsHistory?.data?.addedServices?.length !== 0 ||
            (entitlementsHistory?.data.removedServices?.length !== 0 && (
              <List
                header={<h3>Entitlements History</h3>}
                className="added-services"
                loading={isLoadingEntitlements}
                pagination={{
                  defaultPageSize: 10,
                  total: Number(entitlementsHistory?.headers['x-total-count']),
                  pageSizeOptions: ['10', '20', '50', '100'],
                  showSizeChanger: true,
                }}
              >
                {entitlementsHistory?.data.map((entitlements: any) => (
                  <Collapse
                    onChange={onChange}
                    key={entitlements.contractId + entitlements.updatedAt}
                  >
                    <Panel
                      header={`Snapshot - ${convertDate(
                        entitlements.updatedAt
                      )}`}
                      key={entitlements.contractId}
                      // extra={
                      //   <Tooltip title="Feature not yet enabled">
                      //     <Button
                      //       type="primary"
                      //       disabled
                      //       onClick={(event) => {
                      //         event.stopPropagation();
                      //         handleRevert(
                      //           entitlements.contractId,
                      //           entitlements.updatedAt
                      //         );
                      //       }}
                      //     >
                      //       Revert
                      //     </Button>
                      //   </Tooltip>
                      // }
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
                              <strong>Service Updated:</strong>{' '}
                              {entitlements.serviceUpdated ? (
                                <Tag color="green">Entitlement Updated</Tag>
                              ) : (
                                <Tag color="default">-</Tag>
                              )}
                            </li>
                            <li>
                              <strong>Asset Updated:</strong>{' '}
                              {entitlements.assetUpdated ? (
                                <Tag color="green">Asset Updated</Tag>
                              ) : (
                                <Tag color="default">-</Tag>
                              )}
                            </li>
                          </ul>
                        </Col>
                      </Row>
                      <Row>
                        <Col span={12}>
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
                        </Col>
                        <Col span={12}>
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
                        </Col>
                      </Row>
                    </Panel>
                  </Collapse>
                ))}
              </List>
            ))}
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

export default ContractEntitlements;
