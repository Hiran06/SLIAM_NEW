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
  function dataCenter(data: LatLngTuple[]) {
    let sLat = 0;
    let sLong = 0;
    for (let i = 0; i < data.length; i += 1) {
      sLat += data[i][0];
      sLong += data[i][1];
    }
    const cLat = sLat / data.length;
    const cLong = sLong / data.length;
    const coords: LatLngTuple = [cLat, cLong];
    return coords;
  }
  function dataZoom(data: LatLngTuple[]) {
    const lats: number[] = [];
    const longs: number[] = [];
    for (let i = 0; i < data.length; i += 1) {
      lats.push(data[i][0]);
      longs.push(data[i][1]);
    }
    const absDiffLat = Math.abs(Math.max(...lats) - Math.min(...lats));
    const absDiffLong = Math.abs(Math.max(...longs) - Math.min(...longs));
    const zoomLat = Math.log2(360 / absDiffLat);
    const zoomLong = Math.log2(720 / absDiffLong);

    return Math.min(zoomLat, zoomLong);
  }
  const [mapData, setMapData] = useState(sampleBreakFixData);
  const [mapCenter, setMapCenter] = useState(dataCenter(sampleBreakFixData));
  const [mapZoom, setMapZoom] = useState(dataZoom(sampleBreakFixData));

  useEffect(() => {
    setMapData(mapData);
    console.log(mapData);
    setMapCenter(mapCenter);
    console.log(mapCenter);
    setMapZoom(mapZoom);
    console.log(mapZoom);
  }, [mapData, setMapData, mapCenter, setMapCenter, mapZoom, setMapZoom]);

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={8}>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Services</b>
              </h1>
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
                  setMapCenter(dataCenter(sampleBreakFixData));
                  setMapZoom(dataZoom(sampleBreakFixData));
                }}
              >
                <span style={{ color: '#000000' }}>
                  <b>20 </b>
                </span>
                {}
                Break Fixes
              </button>
              <p />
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
                  setMapCenter(dataCenter(sampleSoftwareUpdateData));
                  setMapZoom(dataZoom(sampleSoftwareUpdateData));
                }}
              >
                <span style={{ color: '#000000' }}>
                  <b>18 </b>
                </span>
                {}
                Software Update
              </button>
              <p />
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
                  setMapCenter(dataCenter(samplePartsReplacementData));
                  setMapZoom(dataZoom(samplePartsReplacementData));
                }}
              >
                <span style={{ color: '#000000' }}>
                  <b>44 </b>
                </span>
                {}
                Parts Replacement
              </button>
              <p />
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
                <span style={{ color: '#000000' }}>
                  <b> 39 </b>
                </span>
                {}
                Service A
              </button>
              <p />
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
                <span style={{ color: '#000000' }}>
                  <b>30 </b>
                </span>
                {}
                Service B
              </button>
              <p />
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
                <span style={{ color: '#000000' }}>
                  <b>60 </b>
                </span>
                {}
                Service C
              </button>
              <p />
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
                <span style={{ color: '#000000' }}>
                  <b>50 </b>
                </span>
                {}
                Service D
              </button>
            </Card>
          </Col>
          <Col span={16}>
            <Card>
              <AssetMapReact
                redData={mapData}
                center={mapCenter}
                zoom={mapZoom}
              />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default NCRClientHome;
