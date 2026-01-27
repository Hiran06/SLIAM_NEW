import React, { Children, useEffect, useState } from 'react';

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Card,
  Col,
  Collapse,
  Divider,
  Empty,
  List,
  Modal,
  Result,
  Row,
  Spin,
  Table,
  Tag,
  Tooltip,
  notification,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';

import AssetService from '../../APIServices/AssetService';
import ContractService from '../../APIServices/ContractService';
import { UserRole } from '../../auth/AuthProvider';
import { useUserPreferences } from '../../Context/UserPreferencesProvider';
import useAuth from '../../hooks/useAuth';
import { AssetMoveHistoryType } from '../../models/AssetMoveHistoryType';
import { AssetType } from '../../models/AssetType';
import { ServiceType } from '../../models/ServiceType';
import { convertDate } from '../../utils/ConvertDate';
import ServiceMappingModal from '../ServiceMappingModal/ServiceMappingModal';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

interface ContractEntitlementsProps {
  singleAsset: AssetType;
}
const { Panel } = Collapse;

const AssetEntitlements: React.FC<ContractEntitlementsProps> = ({
  singleAsset,
}) => {
  const { auth } = useAuth();
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);

  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);

  const [revertModal, setRevertModal] = useState(false);
  const [revertModalData, setRevertModalData] = useState(false);
  const [snapshotId, setSnapshotId] = useState('');
  const [dateId, setDateId] = useState('');
  const [filters, setFilters] = useState('serviceUpdated=true');
  const [api, contextHolder] = notification.useNotification();
  const [serviceMappingModal, setServiceMappingModal] = useState(false);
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

  const openServiceMapping = () => {
    setServiceMappingModal(true);
  };

  const columns: ColumnsType<ServiceType> = [
    {
      title: 'SID Type',
      dataIndex: 'serviceType',
      key: 'serviceType',
      render: (_, record) => {
        return <span>{record.category}</span>;
      },
    },
    {
      title: 'SID Description',
      dataIndex: 'serviceDescription',
      key: 'serviceDescription',
      render: (_, record) => {
        return (
          <Tooltip title={record.serviceDesc}>
            <span className="truncate block w-96 cursor-pointer">
              {record.serviceDesc}
            </span>
          </Tooltip>
        );
      },
    },

    {
      title: 'Service ID',
      dataIndex: 'serviceNbr',
      key: 'serviceNbr',
    },

    {
      title: 'Contracts Identifier',
      dataIndex: 'contractIdentifier',
      key: 'contractIdentifier',
    },

    {
      title: 'Category',
      dataIndex: 'serviceCategory',
      key: 'serviceCategory',
    },

    {
      title: 'Status',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (record.recommendedAction === 'ADD') {
          return <Tag color="blue">Proposed</Tag>;
        }
        if (record.added || record.autoUpdate || record.active) {
          return (
            <Tag
              color="green"
              className="tag-link"
              onClick={() => openServiceMapping()}
            >
              Active
            </Tag>
          );
        }
        return <Tag color="default">-</Tag>;
      },
    },
    /* {
      title: 'Added',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (record.autoUpdate && record.added === true) {
          return (
            <Tag
              color="blue"
              className="tag-link"
              onClick={() => openServiceMapping()}
            >
              Auto Added
            </Tag>
          );
        }
        if (!record.autoUpdate && record.added === true) {
          return <Tag color="purple">Manually Added</Tag>;
        }

        return <Tag color="default">-</Tag>;
      },
    }, */
    {
      title: 'Recommended Action',
      dataIndex: 'recommendedAction',
      key: 'recommendedAction',
      render: (_, record) => {
        if (record.recommendedAction === 'REMOVE') {
          return <Tag color="red">REMOVE</Tag>;
        }
        if (record.recommendedAction === 'ADD') {
          return <Tag color="blue">ADD</Tag>;
        }
        return <Tag color="default">-</Tag>;
      },
    },
  ];

  // serviceUpdated flag

  const { data: entitlementsHistory, isLoading: isLoadingEntitlements } =
    useQuery({
      queryKey: [
        'entitlementHistory',
        singleAsset?.id,
        page,
        pageSize,
        filters,
      ],
      queryFn: () =>
        AssetService.getAssetHistory(singleAsset?.id, page, pageSize, filters),
    });

  const onChange = (key: string | string[]) => {
    // console.log(key);
  };

  const handleRevert = (id: string, time: string) => {
    setSnapshotId(id);
    setDateId(time);
    setRevertModal(true);
  };

  const filterRemovedServices = (services: [ServiceType]) => {
    const activeItems = services?.filter(
      (item: ServiceType) =>
        (item.added || item.autoUpdate || item.active) && !item.removed
    );
    return activeItems;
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
      queryClient.invalidateQueries({
        queryKey: ['contracts', 'singleContract'],
      });
    },
    onError: () => {
      openNotificationWithIcon('error', 'Failed', 'Contract revert failed');
    },
  });

  return (
    <Row>
      <Col span={24}>
        <Card
          title="Current Service Contracts"
          className=" snaps"
          loading={isLoadingEntitlements}
          extra={
            !auth?.roles.includes(UserRole.ncrUser) && (
              <Button
                type="primary"
                onClick={() => openServiceMapping()}
                disabled={isLoadingEntitlements}
              >
                Asset Service Contract Mapping
              </Button>
            )
          }
        >
          <Table
            rowHoverable={false}
            columns={columns}
            rowKey={(record) => record.serviceNbr!}
            dataSource={filterRemovedServices(singleAsset?.services)}
            pagination={false}
            locale={{
              emptyText: (
                <Empty description="No service contracts associated with this asset" />
              ),
            }}
          />

          <br />
        </Card>
        <br />
        {!auth?.roles.includes(UserRole.ncrUser) && (
          <Card title="Service Contracts History" className="snaps">
            {entitlementsHistory?.data.length >= 1 ? (
              <>
                <List
                  className="added-services"
                  loading={isLoadingEntitlements}
                  pagination={{
                    defaultPageSize,
                    pageSize,
                    total: Number(
                      entitlementsHistory?.headers['x-total-count']
                    ),
                    pageSizeOptions: ['20', '50', '100'],
                    showSizeChanger: {
                      showSearch: false,
                    },
                    onChange: (pageList: any, pageSizeList: any) => {
                      setPage(pageList - 1);
                      setPageSize(pageSizeList);
                      if (pageSizeList !== pageSize) {
                        setDefaultPageSize(pageSizeList);
                      }
                    },
                    hideOnSinglePage: false,
                  }}
                >
                  <Collapse
                    onChange={onChange}
                    items={entitlementsHistory?.data?.map(
                      (entitlements: AssetMoveHistoryType) => {
                        return {
                          key:
                            entitlements.historyStateId +
                            entitlements.updatedAt,
                          label: `Snapshot - ${convertDate(
                            entitlements.updatedAt
                          )}`,
                          children: (
                            <>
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
                                      <strong>Service Contracts:</strong>{' '}
                                      {entitlements.serviceUpdated ? (
                                        <Tag color="green">
                                          Service Contracts Updated
                                        </Tag>
                                      ) : (
                                        <Tag color="default">-</Tag>
                                      )}
                                    </li>
                                    <li>
                                      <strong>Contract:</strong>{' '}
                                      {entitlements.contractUpdated ? (
                                        <Tag color="green">
                                          Contract Updated
                                        </Tag>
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
                                {entitlements.services.length !== 0 && (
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
                            </>
                          ),
                        };
                      }
                    )}
                  />
                </List>
              </>
            ) : (
              <Empty description="No entitlements history associated with this asset" />
            )}
          </Card>
        )}
      </Col>
      <ServiceMappingModal
        setMappingModal={setServiceMappingModal}
        mappingModal={serviceMappingModal}
        assetClass={singleAsset?.assetClass}
        customerNbr={singleAsset?.customer?.customerNbr}
        productId={singleAsset?.productId}
      />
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
        {setRevertSnapshot.isPending && <Spin />}
      </Modal>
    </Row>
  );
};

export default AssetEntitlements;
