import React, { useState } from 'react';

import { Button, Card, Empty, Input, Modal, Select, Space } from 'antd';
import { ColumnsType } from 'antd/lib/table';

import './AuditTrail.scss';
import { useAuditLog } from '../../hooks/queries/customer-map/useAuditLog';
import { useTableState } from '../../hooks/useTableState';
import { type AuditTrailType } from '../../models/AuditTrailMap';
import { type CustomerMapType } from '../../models/CustomerMap';
import { convertDate } from '../../utils/ConvertDate';
import ClearFilter from '../ClearFilter';
import GenericTable from '../comman/GenericTable';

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
  const [searchField, setSearchField] = useState<string>('Select Field');
  const [searchValue, setSearchValue] = useState<string>('');
  const { Search } = Input;

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const [filters, setFilters] = useState('');

  // fetch data
  const { data: auditLog, isLoading } = useAuditLog(
    page,
    pageSize,
    auditRecord,
    filters
  );

  const selectBefore = (
    <Select
      variant="filled"
      defaultValue="Select Field"
      placeholder="Select Field"
      value={searchField}
      onChange={(e) => setSearchField(e)}
      style={{ width: 200 }}
      getPopupContainer={(trigger) => trigger.parentElement}
      className="border-ncr-brand-light-teal text-center"
      options={searchFields?.map((item: { id: string; value: string }) => {
        return { value: item.id, label: item.value };
      })}
    />
  );

  const handleSearch = (e: any) => {
    tableState.tableRefresh();
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
  };
  const clearFilters = () => {
    tableState.tableRefresh();
    setSearchField('Select Field');
    setSearchValue('');
    setFilters('');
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
    },
    {
      title: 'Execution Status',
      key: 'executionStatus',
      dataIndex: 'executionStatus',
    },
    {
      title: 'Uploaded By',
      key: 'uploadedBy',
      dataIndex: 'uploadedBy',
    },
    {
      title: 'Uploaded At',
      key: 'uploadedAt',
      render: (record: AuditTrailType) => (
        <span className="whitespace-nowrap">
          {convertDate(record.uploadedAt)}
        </span>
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
      <Card title={<span className="text-2xl font-normal">Audit Trail</span>}>
        <Space.Compact className="w-full">
          {selectBefore}
          <Search
            placeholder="Search for Coverage, Quote Number, Execution Status, Uploaded By, Uploaded At"
            size="large"
            enterButton="Search"
            disabled={searchField === 'Select Field'}
            onSearch={(e) => handleSearch(e)}
            value={searchValue}
            prefix={
              searchField !== 'Select Field' && (
                <ClearFilter clearFilters={clearFilters} />
              )
            }
            onChange={(e) => setSearchValue(e.target.value)}
          />
        </Space.Compact>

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
          className="audit-log-table mt-8"
          scroll={{ x: 'max-content' }}
        />
      </Card>
    </Modal>
  );
};

export default AuditTrailModal;
