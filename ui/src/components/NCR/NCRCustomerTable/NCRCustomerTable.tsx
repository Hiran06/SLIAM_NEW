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
  Input,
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
  const { Search } = Input;

  const getSingleCustomerView = (customerID: string) => {
    navigate(`/ncr/customers/${customerID}/overview`);
    sessionStorage.setItem('customer', customerID);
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
      title: 'Contract Count',
      dataIndex: 'contractCount',
      key: 'contractCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.contractCount! - b.contractCount!,
    },
    {
      title: 'Asset Count',
      dataIndex: 'assetCount',
      key: 'assetCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.assetCount! - b.assetCount!,
    },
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

  const onSearch = async (value: string) => {
    setLoadingTable(true);
    try {
      const response = await CustomerService.getCustomerBySearchTerm(value);
      setData(response.data);
      setLoadingTable(false);
    } catch (error: any) {
      setData([]);
      setLoadingTable(false);
    }
  };

  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Customers" className="h-full">
          <div className="search-bar">
            <Search
              placeholder="Search by Customer Name or Customer Number"
              enterButton="Search"
              size="large"
              onSearch={(e) => onSearch(e)}
            />
          </div>
          <br />

          <Table
            columns={columns}
            rowKey={(record) => record.customerNbr!}
            dataSource={data}
            loading={loadingTable}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default NCRCustomerTable;
