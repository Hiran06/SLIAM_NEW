import React, { useEffect, useState } from 'react';

import { Breadcrumb, Button, Card, Col, Input, Row, Table } from 'antd';
import { LatLngTuple } from 'leaflet';
import './SingleContract.scss';
import { useNavigate } from 'react-router-dom';

import {
  contract1,
  contract1AssetLocations,
  contract1AssetLocations1,
} from './SampleContracts/SampleContractData';
import AssetMap from '../AssetMap/AssetMap';
import {
  sampleBreakFixData,
  samplePartsReplacementData1,
} from '../AssetMap/SampleData';
import AssetTable from '../AssetTable/AssetTable';

const SingleContract = () => {
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const singleContractInfo = contract1;
  const moveHistory = contract1AssetLocations1;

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
          <Col span={6}>
            <Breadcrumb>
              <Breadcrumb.Item>Contracts</Breadcrumb.Item>
              <Breadcrumb.Item>Single Contract View</Breadcrumb.Item>
            </Breadcrumb>
            <Button
              className="backButton"
              onClick={() => navigate(`/ncr/contracts`)}
            >
              ← Back
            </Button>
            <Card id="ContractProps">
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Contract Information</b>
              </h1>
              <ul className="AssetPropsList">
                <li>Quote ID: {singleContractInfo.id}</li>
                <li>Contract Number: {singleContractInfo.contractNbr}</li>
                <li>Customer ID: {singleContractInfo.customerId}</li>
                <li>Category: {singleContractInfo.category}</li>
                <li>Customer: {clientCustomer}</li>
                <li>Asset Count: {singleContractInfo.assetCount}</li>
                <li>NCR ID: {singleContractInfo.ncrId}</li>
                <li>Status: {singleContractInfo.status}</li>
                <li>Start Date: {singleContractInfo.startDate}</li>
                <li>End Date: {singleContractInfo.endDate}</li>
                <li>Created: {singleContractInfo.createdAt}</li>
                <li>Updated: {singleContractInfo.updatedAt}</li>
                <li>Active: {singleContractInfo.isActive.toString()}</li>
              </ul>
              <button
                className="updateAssetButton"
                onClick={() => toggleUpdate(true)}
              >
                Update Contract
              </button>
            </Card>
            <Card className="updateProps" id="UpdateProps">
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Update Contract</b>
              </h1>
              <ul className="UpdatePropsList">
                <li>Quote ID</li>
                <li>
                  <Input placeholder={singleContractInfo.id} />
                </li>
                <li>Contract Number</li>
                <li>
                  <Input placeholder={singleContractInfo.contractNbr} />
                </li>
                <li>Customer ID</li>
                <li>
                  <Input placeholder={singleContractInfo.customerId} />
                </li>
                <li>Category</li>
                <li>
                  <Input placeholder={singleContractInfo.category} />
                </li>
                <li>Customer</li>
                <li>
                  <Input
                    placeholder={singleContractInfo.customer}
                    id="Customer"
                  />
                </li>
                <li>NCR ID: {singleContractInfo.ncrId}</li>
                <li>Status: {singleContractInfo.status}</li>
                <li>Start Date: {singleContractInfo.startDate}</li>
                <li>End Date: {singleContractInfo.endDate}</li>
                <li>Active: {singleContractInfo.isActive.toString()}</li>
              </ul>
              <button
                className="saveButton"
                onClick={() => toggleUpdate(false)}
              >
                Save
              </button>
            </Card>
          </Col>
          <Col span={18}>
            <div className="flex-end">
              <Button
                className="pendingTasksButton"
                type="primary"
                onClick={() => navigate(`/ncr/contracts/:id/pending-tasks`)}
              >
                Pending Tasks
              </Button>
            </div>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Assets</b>
              </h1>
              <AssetMap greenData={moveHistory} height={576} />
            </Card>
            <Card>
              <AssetTable />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default SingleContract;
