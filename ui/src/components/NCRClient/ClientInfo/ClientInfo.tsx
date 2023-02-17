import React, { useEffect, useState } from 'react';

import { Breadcrumb, Button, Card, Col, Input, Row, Table } from 'antd';
import { LatLngTuple } from 'leaflet';
import './ClientInfo.scss';
import { useNavigate } from 'react-router-dom';

import { customer1, customer1Locations } from './SampleClient/SampleClientData';
import SitesTable from './SitesTable';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';

const NCRClientInfo = () => {
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const singleCustomerInfo = customer1;
  const locations = customer1Locations;

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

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
            <Card id="ContractProps">
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Client Information</b>
              </h1>
              <ul className="AssetPropsList">
                <li>ID: {singleCustomerInfo.id}</li>
                <li>Customer Number: {singleCustomerInfo.customerNo}</li>
                <li>Customer Name: {singleCustomerInfo.customerName}</li>
                <li>Contact Name: {singleCustomerInfo.contactName}</li>
                <li>Primary Email: {singleCustomerInfo.primaryEmail}</li>
                <li>Primary Phone: {singleCustomerInfo.primaryPhone}</li>
                <li>
                  HQ Address:
                  {singleCustomerInfo.hqAddressLine1.concat(
                    ' ',
                    singleCustomerInfo.hqAddressLine2
                  )}
                </li>
                <li>
                  {singleCustomerInfo.hqCity.concat(
                    ', ',
                    singleCustomerInfo.hqState,
                    ', ',
                    singleCustomerInfo.hqCountry
                  )}
                </li>
                <li>Created: {singleCustomerInfo.createdAt}</li>
                <li>Updated: {singleCustomerInfo.updatedAt}</li>
                <li>Active: {singleCustomerInfo.isactive.toString()}</li>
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
                <li>Active: {singleCustomerInfo.isactive.toString()}</li>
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
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Locations</b>
              </h1>
              <AssetMap redData={locations} />
            </Card>
            <Card>
              <SitesTable />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default NCRClientInfo;
