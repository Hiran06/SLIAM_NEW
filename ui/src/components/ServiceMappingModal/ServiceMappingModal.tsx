import { Modal, Button, Table, Empty } from 'antd';
import { ColumnsType } from 'antd/lib/table';

import { useAssetServiceMapping } from '../../hooks/queries/asset-list/useAssetServiceMapping';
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

const ServiceMappingModal = ({
  setMappingModal,
  mappingModal,
  assetClass,
  customerNbr,
  productId,
}: ServiceMappingModalProps) => {
  const { data: serviceMapping, isLoading: isLoadingServiceMapping } =
    useAssetServiceMapping(assetClass, customerNbr, productId, mappingModal);

  const columns: ColumnsType<ServiceMappingType> = [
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
  ];

  return (
    <Modal
      title={
        <span className="text-2xl font-normal">
          Asset Service Contracts Mapping
        </span>
      }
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
      <Table
        bordered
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
        className="my-4"
        size="middle"
      />
    </Modal>
  );
};

export default ServiceMappingModal;
