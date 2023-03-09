import React, { useEffect, useState } from 'react';

import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import CustomerService from '../../../APIServices/CustomerService';
import { CustomerType } from '../../../models/CustomerType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableData {
  tableData?: CustomerType[];
}

const NCRCustomerTable: React.FC<tableData> = ({ tableData }) => {
  const [data, setData] = useState<CustomerType[]>();
  const [loading, setLoading] = useState(false);
  const [loadingTable, setLoadingTable] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleCustomerView = (customerID: string) => {
    navigate(`/ncr/customers/${customerID}/overview`);
  };

  const columns: ColumnsType<CustomerType> = [
    // {
    //   title: 'Customer ID',
    //   dataIndex: 'id',
    //   key: 'id',
    // },
    {
      title: 'Customer No',
      dataIndex: 'customerNbr',
      key: 'customerNbr',
    },
    {
      title: 'Customer Name',
      dataIndex: 'customerName',
      key: 'customerName',
    },
    {
      title: 'Contact Name',
      dataIndex: 'contactPerson',
      key: 'contactPerson',
    },
    {
      title: 'Primary Email',
      dataIndex: 'primaryEmail',
      key: 'primaryEmail',
    },
    {
      title: 'Primary Phone',
      dataIndex: 'primaryPhone',
      key: 'primaryPhone',
    },
    {
      title: 'HQ Address Line 1',
      dataIndex: 'hqAddressline1',
      key: 'hqAddressline1',
    },

    {
      title: 'HQ State',
      dataIndex: 'hqState',
      key: 'hqState',
    },
    {
      title: 'HQ City',
      dataIndex: 'hqCity',
      key: 'hqCity',
    },
    {
      title: 'HQ Country',
      dataIndex: 'hqCountry',
      key: 'hqCountry',
    },
    // {
    //   title: 'Created At',
    //   dataIndex: 'createdAt',
    //   key: 'createdAt',
    //   render: (time) => {
    //     const datetime = new Date(time);
    //     return datetime.toLocaleDateString();
    //   },
    // },
    // {
    //   title: 'Updated At',
    //   dataIndex: 'updatedAt',
    //   key: 'updatedAt',
    //   render: (time) => {
    //     const datetime = new Date(time);
    //     return datetime.toLocaleDateString();
    //   },
    // },
    {
      title: 'Action',
      key: 'action',
      render: (text, record) => (
        <Space size="middle">
          <Button
            type="primary"
            onClick={() => getSingleCustomerView(record.id!)}
            size="small"
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  const fetchAssetTableData = async () => {
    setLoadingTable(true);
    try {
      const response = await CustomerService.getCustomers();
      console.log(response, 'customers');
      setData(response.data);
      setLoadingTable(false);
    } catch (error: any) {
      setData([]);
      setLoadingTable(false);
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
  }, [tableData]);

  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Customers" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.customerNbr}
            dataSource={data}
            pagination={tableParams.pagination}
            loading={loadingTable}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default NCRCustomerTable;
