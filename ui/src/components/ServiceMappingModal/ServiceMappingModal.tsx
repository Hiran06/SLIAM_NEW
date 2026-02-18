import React, { useEffect } from 'react';

import { useQuery } from '@tanstack/react-query';
import { Modal, Button, Table, Tag, Card, Empty } from 'antd';
import { ColumnsType } from 'antd/lib/table';

import AssetService from '../../APIServices/AssetService';
import { ServiceMappingType } from '../../models/ServiceMappingType';

interface ServiceMappingModalProps {
  setMappingModal: (value: boolean) => void;
  mappingModal: boolean;
  assetClass: string;
  customerNbr: string;
  productId: string;
}

type ServiceMapping = {
  id: string;
  serviceNbr: string;
  serviceType: string;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
  processed: boolean;
  serviceDescription: string;
};

const ServiceMappingModal: React.FC<ServiceMappingModalProps> = ({
  setMappingModal,
  mappingModal,
  assetClass,
  customerNbr,
  productId,
}) => {
  const { data: serviceMapping, isLoading: isLoadingServiceMapping } = useQuery(
    {
      queryKey: ['serviceMapping', customerNbr, assetClass, productId],
      queryFn: () =>
        AssetService.getAssetServiceMapping(assetClass, customerNbr, productId),
      retryOnMount: true,
      staleTime: 0,
      throwOnError: true,
      enabled: mappingModal && !!customerNbr && !!assetClass && !!productId,
    }
  );

  const columns: ColumnsType<ServiceMappingType> = [
    /* {
      title: 'Asset Class',
      dataIndex: 'assetClass',
      key: 'assetClass',
    }, */
    {
      title: 'Service ID',
      dataIndex: 'serviceId',
      key: 'serviceId',
      render: (service: ServiceMapping) => {
        return <span>{service.serviceNbr}</span>;
      },
    },
    {
      title: 'Service description',
      dataIndex: 'serviceId',
      key: 'serviceDescription',
      render: (service: ServiceMapping) => {
        return <span>{service.serviceDescription}</span>;
      },
    },
    {
      title: 'Annual Rate',
      dataIndex: 'annualRate',
      key: 'annualRate',
      align: 'right',
      render: (text) => {
        return <span>{text ? `${text}` : ''}</span>;
      },
    },
    {
      title: 'Coverage',
      dataIndex: 'coverage',
      key: 'coverage',
      align: 'right',
    },

    /* {
      title: 'Status',
      dataIndex: 'isactive',
      key: 'isactive',
      render: (text) => {
        return (
          <Tag color={text ? 'green' : 'red'}>
            {text ? 'Active' : 'Inactive'}
          </Tag>
        );
      },
    }, */
  ];

  return (
    <Modal
      title="Asset Service Contracts Mapping"
      open={mappingModal}
      onCancel={() => setMappingModal(false)}
      destroyOnHidden
      width="90%"
      footer={[
        <Button key="back" size="large" onClick={() => setMappingModal(false)}>
          Close
        </Button>,
      ]}
    >
      <Card>
        <Table
          rowHoverable={false}
          columns={columns}
          id="recent-uploads"
          rowKey={(record) => record.id!}
          dataSource={serviceMapping?.data}
          loading={isLoadingServiceMapping}
          pagination={false}
          locale={{
            emptyText: (
              <Empty
                description={`No Service Contracts available for this asset class: ${assetClass} with a customer number: ${customerNbr}`}
              />
            ),
          }}
        />
      </Card>
    </Modal>
  );
};

export default ServiceMappingModal;
