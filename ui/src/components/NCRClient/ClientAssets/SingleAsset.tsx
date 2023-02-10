import React, { useEffect, useState } from 'react';

import { Card, Col, Row, Table } from 'antd';
import { LatLngTuple } from 'leaflet';

import './SingleAsset.scss';
import {
  Asset,
  asset1,
  asset1MoveHistory,
  asset2,
  asset2MoveHistory,
  asset3,
  asset3MoveHistory,
  asset4,
  asset4MoveHistory,
} from './SampleAssetData/SampleAssets';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';

const SingleAsset = () => {
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const singleAssetInfo = asset1;
  const moveHistory = asset1MoveHistory;

  const currentServices = [
    {
      key: '1',
      serviceno: '6622-2000-6000',
      servicetype: 'Break Fix',
      start: '2021-12-01',
      end: '2023-12-01',
    },
    {
      key: '2',
      serviceno: '1234-5678-9101',
      servicetype: 'Software Update',
      start: '2022-01-01',
      end: '2024-01-01',
    },
    {
      key: '3',
      serviceno: '9876-5432-1111',
      servicetype: 'Service A',
      start: '2022-01-01',
      end: '2024-01-01',
    },
    {
      key: '4',
      serviceno: '9625-5432-5678',
      servicetype: 'Service B',
      start: '2022-04-01',
      end: '2023-04-01',
    },
    {
      key: '5',
      serviceno: '9612-3456-7890',
      servicetype: 'Service C',
      start: '2022-05-01',
      end: '2024-05-01',
    },
  ];
  const pastServices = [
    {
      key: '1',
      serviceno: '6622-2000-6000',
      servicetype: 'Break Fix',
      start: '2021-12-01',
      end: '2022-12-01',
    },
    {
      key: '2',
      serviceno: '1029-3847-5665',
      servicetype: 'Service D',
      start: '2022-01-01',
      end: '2023-01-01',
    },
    {
      key: '3',
      serviceno: '5647-3829-1001',
      servicetype: 'Service E',
      start: '2020-01-01',
      end: '2021-01-01',
    },
  ];

  const columns = [
    {
      title: 'Service Number',
      dataIndex: 'serviceno',
      key: 'serviceno',
    },
    {
      title: 'Service Type',
      dataIndex: 'servicetype',
      key: 'servicetype',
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

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={6}>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Asset Information</b>
              </h1>
              <ul className="AssetPropsList">
                <li>ID: {singleAssetInfo.id}</li>
                <li>Item Instance: {singleAssetInfo.itemInstance}</li>
                <li>Manufacturer: {singleAssetInfo.manufacturer}</li>
                <li>Product ID: {singleAssetInfo.productId}</li>
                <li>Serial Number: {singleAssetInfo.serialNumber}</li>
                <li>Software Key ID: {singleAssetInfo.softwareKeyId}</li>
                <li>Owner: {singleAssetInfo.owner}</li>
                <li>Retired: {singleAssetInfo.isRetired}</li>
                <li>Contract ID: {singleAssetInfo.contractId}</li>
                <li>Status: {singleAssetInfo.status}</li>
                <li>Created: {singleAssetInfo.createdAt}</li>
                <li>Updated: {singleAssetInfo.updatedAt}</li>
                <li>Active: {singleAssetInfo.isActive.toString()}</li>
              </ul>
              <button className="updateAssetButton">Update Asset</button>
            </Card>
          </Col>
          <Col span={10}>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Services</b>
              </h1>
              <h2 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
                Current Services
              </h2>
              <Table
                dataSource={currentServices}
                columns={columns}
                pagination={false}
              />
              <h2 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
                Past Services
              </h2>
              <Table
                dataSource={pastServices}
                columns={columns}
                pagination={false}
              />
            </Card>
          </Col>
          <Col span={8}>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Move History</b>
              </h1>
              <AssetMap
                redData={moveHistory.reconLocations}
                blueData={moveHistory.pastLocations}
                greenData={moveHistory.currentLocation}
              />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default SingleAsset;
