import React, { useEffect, useState } from 'react';

import { Card, Col, Divider, Row } from 'antd';
import { LatLngTuple } from 'leaflet';

import AssetMapReact from '../../AssetMap/AssetMapReact';
import {
  sampleBreakFixData,
  samplePartsReplacementData,
  sampleServiceAData,
  sampleServiceBData,
  sampleServiceCData,
  sampleServiceDData,
  sampleSoftwareUpdateData,
} from '../../AssetMap/SampleData';

const NCRClientHome = () => {
  // fetch customer data from api
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer')
      .then((response) => response.json())
      .then((data) => console.log(data));
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);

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
              <ul>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(sampleBreakFixData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 20 </b>
                    Break Fixes
                  </button>
                </li>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(sampleSoftwareUpdateData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 18 </b>
                    Software Update
                  </button>
                </li>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(samplePartsReplacementData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 44 </b>
                    Parts Replacement
                  </button>
                </li>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceAData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 39 </b>
                    Service A
                  </button>
                </li>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceBData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 30 </b>
                    Service B
                  </button>
                </li>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceCData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 60 </b>
                    Service C
                  </button>
                </li>
                <li>
                  <button
                    style={{
                      fontSize: 'xx-large',
                      color: '#5a5a5a',
                      marginBottom: '1px',
                      background: 'none',
                      border: 'none',
                    }}
                    onClick={() => {
                      setMapData(sampleServiceDData);
                    }}
                  >
                    <b style={{ color: '#000000' }}> 50 </b>
                    Service D
                  </button>
                </li>
              </ul>
            </Card>
          </Col>
          <Col span={16}>
            <Card>
              <AssetMapReact redData={mapData} />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default NCRClientHome;
