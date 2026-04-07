import React, { useEffect, useState } from 'react';

import { useQuery } from '@tanstack/react-query';
import { Button, Card, Empty, Input, Modal, Select, Table } from 'antd';
import { ColumnsType } from 'antd/lib/table';

import './AuditTrail.scss';
import AuditTrailService from '../../APIServices/AuditTrailService';
import { useUserPreferences } from '../../Context/UserPreferencesProvider';
import { type AuditTrailType } from '../../models/AuditTrailMap';
import { type CustomerMapType } from '../../models/CustomerMap';
import { convertDate } from '../../utils/ConvertDate';
import ClearFilter from '../ClearFilter';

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
  // const [customerMapData, setCustomerMapData] = useState(customerMap);
  const { Search } = Input;
  const { Option } = Select;

  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = React.useState(0);
  const [pageSize, setPageSize] = React.useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [filters, setFilters] = useState('');

  // fetch data
  const { data: auditLog, isLoading } = useQuery({
    queryKey: ['audit-log-customer-map', page, pageSize, auditRecord, filters],
    queryFn: () =>
      AuditTrailService.getAuditLog(page, pageSize, auditRecord, filters),
  });

  const selectBefore = (
    <div>
      <Select
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setSearchField(e)}
        style={{ width: 200 }}
        getPopupContainer={(trigger) => trigger.parentElement}
      >
        {searchFields?.map((item: { id: string; value: string }) => {
          return (
            <Option key={item.id} value={item.id}>
              {item.value}
            </Option>
          );
        })}
      </Select>
    </div>
  );

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

  const handleSearch = (e: any) => {
    tableRefresh();
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
  };
  const clearFilters = () => {
    tableRefresh();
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
        <div className="flex flex-col w-72 whitespace-pre-wrap">
          <span>{record.executionSummary}</span>
        </div>
      ),
    },
  ];
  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };
  return (
    <Modal
      title="Audit Trail"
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
      <Card>
        <div className="search-bar">
          <Search
            addonBefore={selectBefore}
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
        </div>
        <br />
        <Table
          rowHoverable={false}
          columns={columns}
          rowKey={(record) => record.id!}
          id="audit-trail"
          loading={isLoading}
          dataSource={auditLog?.data}
          locale={{
            emptyText: <Empty description="No audit log data" />,
          }}
          onChange={handleChange}
          className="audit-log-table"
          pagination={{
            defaultPageSize,
            current: page + 1,
            pageSize,
            total: Number(auditLog?.headers['x-total-count']),
            pageSizeOptions: ['20', '50', '100'],
            showSizeChanger: {
              showSearch: false,
            },
            hideOnSinglePage: false,
          }}
        />
      </Card>
    </Modal>
  );
};

export default AuditTrailModal;
