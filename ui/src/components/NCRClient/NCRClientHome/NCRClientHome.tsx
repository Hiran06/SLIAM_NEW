import React, { useEffect, useState } from 'react';

import { Button, Card, Col, Divider, Row } from 'antd';
import { LatLngTuple } from 'leaflet';

import './NCRClientHome.scss';

import AssetMap from '../../AssetMap/AssetMap';
import {
  sampleBreakFixData1,
  samplePartsReplacementData1,
  samplePinDataObj,
  sampleServiceAData1,
  sampleServiceBData1,
  sampleServiceCData1,
  sampleServiceDData1,
  sampleSoftwareUpdateData1,
} from '../../AssetMap/SampleData';

const NCRClientHome = () => {
  const [assetLength, setAssetLength] = useState(0);
  const [assetPending, setAssetPending] = useState(0);
  const [assetChanges, setAssetChanges] = useState(0);
  // fetch customer data from api
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] =
    useState<samplePinDataObj[]>(sampleBreakFixData1);

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={8}>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Services</b>
              </h1>
              <ul className="buttonsList">
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(sampleBreakFixData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {sampleBreakFixData1.length.toString().concat(' ')}
                      {}
                    </b>
                    Break Fixes
                  </Button>
                </li>
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(sampleSoftwareUpdateData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {sampleSoftwareUpdateData1.length.toString().concat(' ')}
                      {}
                    </b>
                    Software Update
                  </Button>
                </li>
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(samplePartsReplacementData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {samplePartsReplacementData1.length
                        .toString()
                        .concat(' ')}
                      {}
                    </b>
                    Parts Replacement
                  </Button>
                </li>
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceAData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {sampleServiceAData1.length.toString().concat(' ')}
                      {}
                    </b>
                    Service A
                  </Button>
                </li>
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceBData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {sampleServiceBData1.length.toString().concat(' ')}
                      {}
                    </b>
                    Service B
                  </Button>
                </li>
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceCData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {sampleServiceCData1.length.toString().concat(' ')}
                      {}
                    </b>
                    Service C
                  </Button>
                </li>
                <li>
                  <Button
                    className="serviceButton"
                    type="text"
                    style={{
                      fontSize: '33px',
                      textAlign: 'left',
                      color: '#6b6b6b',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceDData1);
                    }}
                  >
                    <b style={{ color: '#5a5a5a' }}>
                      {}
                      {sampleServiceDData1.length.toString().concat(' ')}
                      {}
                    </b>
                    Service D
                  </Button>
                </li>
              </ul>
            </Card>
          </Col>
          <Col span={16}>
            <Card>
              <AssetMap yellowData={mapData} />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default NCRClientHome;
