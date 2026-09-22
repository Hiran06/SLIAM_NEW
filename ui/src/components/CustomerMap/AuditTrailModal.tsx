import React, { useEffect } from 'react';

import { Button, Empty, Modal } from 'antd';
import { ColumnsType } from 'antd/lib/table';

import './AuditTrail.scss';
import { useAuditLog } from '../../hooks/queries/customer-map/useAuditLog';
import { useTableState } from '../../hooks/useTableState';
import { type AuditTrailType } from '../../models/AuditTrailMap';
import { type CustomerMapType } from '../../models/CustomerMap';
import { convertDate } from '../../utils/ConvertDate';
import GenericTable from '../comman/GenericTable';
import TableAuditTrailColFilters from './TableAuditTrailColFilters';
import { useMultipleFilters } from '../../hooks/useMultipleFilters';

type AuditTrailModalProps = {
  setAuditTrail: React.Dispatch<React.SetStateAction<boolean>>;
  auditTrail: boolean;
  searchFields?: { id: string; value: string }[];
  auditRecord: CustomerMapType;
};

const AuditTrailModal = ({
  auditTrail,
  setAuditTrail,
  searchFields,
  auditRecord,
}: AuditTrailModalProps) => {
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const clearFilters = () => {
    tableState.tableRefresh();
    handleClearAll();
  };

  const columns: ColumnsType<AuditTrailType> = [
    {
      title: 'Class (First 4 digit of Prod ID)',
      dataIndex: 'assetClass',
      key: 'assetClass',
    },
    {
      title: 'Product ID',
      key: 'productId',
      render: (record: AuditTrailType) => (
        <span className=" whitespace-nowrap">{record.productId}</span>
      ),
    },
    {
      title: 'Service ID',
      key: 'serviceNbr',
      render: (record: AuditTrailType) => (
        <span className=" whitespace-nowrap">{record.serviceNbr}</span>
      ),
    },
    {
      title: 'Service Description',
      key: 'serviceDescription',
      render: (record: AuditTrailType) => (
        <span className="flex w-72 whitespace-break-spaces">
          {record.serviceDescription}
        </span>
      ),
    },
    {
      title: 'Annual Rate',
      key: 'annualRate',
      dataIndex: 'annualRate',
    },
    {
      title: 'Coverage',
      key: 'coverage',
      dataIndex: 'coverage',
      filterDropdown: (props) =>
        TableAuditTrailColFilters(
          props,
          'coverage',
          'Coverage',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: 'Customer Number',
      key: 'customerNbr',
      dataIndex: 'customerNbr',
    },
    {
      title: 'Quote Number',
      key: 'quoteNbr',
      dataIndex: 'quoteNbr',
      filterDropdown: (props) =>
        TableAuditTrailColFilters(
          props,
          'quoteNbr',
          'Quote Number',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: 'Execution Status',
      key: 'executionStatus',
      dataIndex: 'executionStatus',
      filterDropdown: (props) =>
        TableAuditTrailColFilters(
          props,
          'executionStatus',
          'Execution Status',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: 'Uploaded By',
      key: 'uploadedBy',
      dataIndex: 'uploadedBy',
      filterDropdown: (props) =>
        TableAuditTrailColFilters(
          props,
          'uploadedBy',
          'Uploaded By',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: 'Uploaded At',
      key: 'uploadedAt',
      render: (record: AuditTrailType) => (
        <span className="whitespace-nowrap">
          {convertDate(record.uploadedAt)}
        </span>
      ),
      filterDropdown: (props) =>
        TableAuditTrailColFilters(
          props,
          'uploadedAt',
          'Uploaded At',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: 'Execution Summary',
      key: 'executionSummary',
      render: (record: AuditTrailType) => (
        <div className="flex flex-col whitespace-pre-wrap">
          <span>{record.executionSummary}</span>
        </div>
      ),
    },
  ];

  // fetch data
  const { data: auditLog, isLoading } = useAuditLog(
    page,
    pageSize,
    auditRecord,
    multipleFilters
  );

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <Modal
      open={auditTrail}
      onCancel={() => setAuditTrail(false)}
      afterClose={() => clearFilters()}
      destroyOnHidden
      width="90%"
      footer={[
        <Button key="back" size="large" onClick={() => setAuditTrail(false)}>
          Close
        </Button>,
      ]}
    >
      <h1 className="text-2xl font-normal mb-4">Audit Trail</h1>
      <GenericTable<AuditTrailType>
        columns={columns}
        rowKey={(record) => record.id!}
        id="audit-trail"
        loading={isLoading}
        dataSource={auditLog?.data}
        totalCount={Number(auditLog?.headers['x-total-count'])}
        page={page}
        pageSize={pageSize}
        defaultPageSize={defaultPageSize}
        onPageChange={tableState.handlePageChange}
        sortBy={sortBy}
        sortOrder={sortOrder}
        onSort={tableState.handleSort}
        locale={{
          emptyText: <Empty description="No audit log data" />,
        }}
        className="audit-log-table mt-4"
        scroll={{ x: 'max-content' }}
        filterChips={{
          multipleFilters,
          onClearFilter: handleClearSingleFilter,
          onClearAll: handleClearAll,
        }}
      />
    </Modal>
  );
};

export default AuditTrailModal;
