import React, { useEffect, useState } from 'react';

import { Card, Col, Divider, Row } from 'antd';
import { LatLngTuple } from 'leaflet';

import './NCRClientHome.scss';

import AssetsService from '../../../APIServices/AssetsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import AssetMap from '../../AssetMap/AssetMap';
import {
  sampleBreakFixData,
  samplePartsReplacementData,
  sampleServiceAData,
  sampleServiceBData,
  sampleServiceCData,
  sampleServiceDData,
  sampleSoftwareUpdateData,
} from '../../AssetMap/SampleData';
import AssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';

const NCRClientHome = () => {
  const { singleClient } = useClient();
  const [assetLength, setAssetLength] = useState(0);
  const [assetPending, setAssetPending] = useState(0);
  const [assetChanges, setAssetChanges] = useState(0);
  const [tableData, setTableData] = useState<AssetType[]>();
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets();
      setAssetLength(response.data.length);
    } catch (error: any) {
      setTableData([]);
      console.log(error);
    }
  };

  const fetchAssetByStatus = async (status: string) => {
    try {
      const response = await AssetsService.getAssetsByStatus(
        status,
        singleClient?.id as string
      );
      if (status === 'Pending') {
        setAssetPending(response.data.length);
      }
      setTableData(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    fetchAssetByStatus('Pending');
    fetchAssetByStatus('Changes');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [singleClient]);
  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  return (
    <>
      <Row gutter={20}>
        <Col span={8}>
          <Card title="Assets Pending Approval">
            <p className="status-title">{assetPending}</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Changes">
            <p className="status-title">{assetChanges}</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Active">
            <p className="status-title">{assetLength}</p>
          </Card>
        </Col>
      </Row>
      <Row gutter={20} style={{ marginTop: '20px' }}>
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
            <AssetMap redData={mapData} />
          </Card>
        </Col>
      </Row>
      <br />
      <Row gutter={16}>
        <Col span={24}>
          <NCRAssetTable tableData={tableData!} />
        </Col>
      </Row>
    </>
  );
};

export default NCRClientHome;
