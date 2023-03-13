import React, { useEffect, useState } from 'react';

import { Breadcrumb, Button, Card, Col, Input, Menu, Row, Table } from 'antd';
import { LatLngTuple } from 'leaflet';
import './SingleClientContract.scss';
import { Link, useNavigate } from 'react-router-dom';

import {
  contract1,
  contract1AssetLocations,
} from './SampleContracts/SampleContractData';
import * as ROUTES from '../../../Routes/Routes';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';
import MiniAssetTable from '../../AssetTable/MiniAssetTable';

const ContractPendingTasks = () => {
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const singleContractInfo = contract1;
  const moveHistory = contract1AssetLocations;

  const pendingTasks = [
    {
      key: '1',
      serviceNo: '6622-2000-6000',
      serviceType: 'Break Fix',
      start: '2021-12-01',
      end: '2023-12-01',
    },
    {
      key: '2',
      serviceNo: '1234-5678-9101',
      serviceType: 'Software Update',
      start: '2022-01-01',
      end: '2024-01-01',
    },
    {
      key: '3',
      serviceNo: '9876-5432-1111',
      serviceType: 'Service A',
      start: '2022-01-01',
      end: '2024-01-01',
    },
    {
      key: '4',
      serviceNo: '9625-5432-5678',
      serviceType: 'Service B',
      start: '2022-04-01',
      end: '2023-04-01',
    },
    {
      key: '5',
      serviceNo: '9612-3456-7890',
      serviceType: 'Service C',
      start: '2022-05-01',
      end: '2024-05-01',
    },
  ];

  const columns = [
    {
      title: 'Service Number',
      dataIndex: 'serviceNo',
      key: 'serviceNo',
    },
    {
      title: 'Service Type',
      dataIndex: 'serviceType',
      key: 'serviceType',
    },
    {
      title: 'Start Date',
      dataIndex: 'start',
      key: 'start',
    },
    {
      title: 'End Date',
      dataIndex: 'end',
      key: 'end',
    },
  ];

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  const [clientCustomer, setCustomer] = useState<string>(
    singleContractInfo.customer
  );
  const handleChange = (e: any) => {
    setCustomer(e.target.value);
    console.log(e.target.value);
    console.log('hi??');
  };

  const navigate = useNavigate();
  const toggleUpdate = (showInput: boolean) => {
    const contractProps = document.getElementById('ContractProps')!;
    const updateProps = document.getElementById('UpdateProps')!;

    if (showInput) {
      contractProps.style.display = 'none';
      updateProps.style.display = 'block';
    } else {
      contractProps.style.display = 'block';
      updateProps.style.display = 'none';
    }
  };

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={24}>
            <Breadcrumb>
              <Breadcrumb.Item>Contracts</Breadcrumb.Item>
              <Breadcrumb.Item>Single Contract View</Breadcrumb.Item>
              <Breadcrumb.Item>Pending Tasks</Breadcrumb.Item>
            </Breadcrumb>
            <Button
              className="backButton"
              onClick={() => navigate(`/ncr/contracts/:id`)}
            >
              ← Back
            </Button>
            <Menu mode="horizontal" theme="light" className="navMenu">
              <Menu.Item
                key="pending-tasks"
                onClick={() => navigate(`/ncr/contracts/:id/pending-tasks`)}
              >
                Contract Pending Tasks
              </Menu.Item>
              <Menu.Item
                key="services"
                onClick={() => navigate(`/ncr/contracts/:id/services`)}
              >
                Contract Entitlements
              </Menu.Item>
            </Menu>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Pending Tasks</b>
              </h1>
              <Table
                dataSource={pendingTasks}
                columns={columns}
                pagination={false}
              />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default ContractPendingTasks;
