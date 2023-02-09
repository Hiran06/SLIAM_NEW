import React, { useEffect, useState } from 'react';

import { Card, Col, Divider, Row } from 'antd';
import { LatLngTuple } from 'leaflet';

import './NCRClientHome.scss';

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
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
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
              <ul className="buttonsList">
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(sampleBreakFixData);
                    }}
                  >
                    <b>
                      {}
                      {sampleBreakFixData.length.toString().concat(' ')}
                      {}
                    </b>
                    Break Fixes
                  </button>
                </li>
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(sampleSoftwareUpdateData);
                    }}
                  >
                    <b>
                      {}
                      {sampleSoftwareUpdateData.length.toString().concat(' ')}
                      {}
                    </b>
                    Software Update
                  </button>
                </li>
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(samplePartsReplacementData);
                    }}
                  >
                    <b>
                      {}
                      {samplePartsReplacementData.length.toString().concat(' ')}
                      {}
                    </b>
                    Parts Replacement
                  </button>
                </li>
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(sampleServiceAData);
                    }}
                  >
                    <b>
                      {}
                      {sampleServiceAData.length.toString().concat(' ')}
                      {}
                    </b>
                    Service A
                  </button>
                </li>
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(sampleServiceBData);
                    }}
                  >
                    <b>
                      {}
                      {sampleServiceBData.length.toString().concat(' ')}
                      {}
                    </b>
                    Service B
                  </button>
                </li>
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(sampleServiceCData);
                    }}
                  >
                    <b>
                      {}
                      {sampleServiceCData.length.toString().concat(' ')}
                      {}
                    </b>
                    Service C
                  </button>
                </li>
                <li>
                  <button
                    className="serviceButton"
                    type="button"
                    onClick={() => {
                      setMapData(sampleServiceDData);
                    }}
                  >
                    <b>
                      {}
                      {sampleServiceDData.length.toString().concat(' ')}
                      {}
                    </b>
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
