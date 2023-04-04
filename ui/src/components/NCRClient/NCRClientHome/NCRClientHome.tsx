/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { Button, Card, Col, Divider, Empty, Row, Space, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { LatLngTuple } from 'leaflet';
import { useNavigate, useLocation } from 'react-router-dom';

import './NCRClientHome.scss';

import AssetsService from '../../../APIServices/AssetsService';
import CustomerService from '../../../APIServices/CustomerService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import { CustomerType } from '../../../models/CustomerType';
import { samplePinDataObj } from '../../../models/PinDataType';
import AssetMap from '../../AssetMap/AssetMap';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import ClientAssets from '../ClientAssets/ClientAssets';

const NCRClientHome = () => {
  const { singleClient } = useClient();
  const [assetLength, setAssetLength] = useState(0);
  const [assetPending, setAssetPending] = useState(0);
  const [assetChanges, setAssetChanges] = useState(0);
  const [customerDetails, setCustomerDetails] = useState<CustomerType>();
  const navigate = useNavigate();
  const location = useLocation();
  const lastSegment = location.pathname.split('/').pop();

  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [tableData, setTableData] = useState<AssetType[]>();

  const convertGeotagData = (geotagPoint: string | undefined) => {
    const geotagPoint2 = geotagPoint || '0, 0';
    const latLonArray = geotagPoint2.split(', ');
    const latLon: LatLngTuple = [
      Number(latLonArray[0]),
      Number(latLonArray[1]),
    ];
    return latLon;
  };
  const getPendingAssetData = (sites: any) => {
    const newAssetsList: samplePinDataObj[] = [];
    // eslint-disable-next-line
    const assetsList: AssetType[] = sites!;
    for (let i = 0; i < assetsList?.length; i += 1) {
      newAssetsList.push({
        address: ''.concat(
          assetsList[i].site?.addressLine1!,
          ', ',
          assetsList[i].site?.city!,
          ', ',
          assetsList[i].site?.state!,
          ' ',
          assetsList[i].site?.postalCode!,
          ', ',
          assetsList[i].site?.country!
        ),
        serial: assetsList[i].serialNbr!,
        id: assetsList[i].id!,
        coords: convertGeotagData(assetsList[i].site?.geotag!),
      });
    }
    setMapData(newAssetsList);
    return newAssetsList;
  };

  const fetchAssetByStatus = async (status: string) => {
    try {
      // /assets?status=PendingApproval&page=0&size=5
      const response = await AssetsService.getAssets(
        `?customerId=${singleClient?.id}&status=PendingApproval`
      );
      if (status === 'PendingApproval') {
        setAssetPending(response.data.length);
      }
      setTableData(response.data);
      getPendingAssetData(response.data);
      console.log(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  const getCustomerDetails = async () => {
    try {
      const response = await CustomerService.getCustomerByID(singleClient?.id!);
      setCustomerDetails(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets(
        `?customerId=${singleClient?.id}`
      );
      setAssetLength(response.data.length);
      fetchAssetByStatus('PendingApproval');
    } catch (error: any) {
      setTableData([]);
      console.log(error);
    }
  };

  const getSingleAssetView = (assetID: string) => {
    if (lastSegment === 'overview') {
      navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
    } else {
      navigate(`assets/${assetID}`);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    getCustomerDetails();
  }, [singleClient]);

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
            <p className="status-title">{customerDetails?.assetCount}</p>
          </Card>
        </Col>
      </Row>
      <br />
      <NCRAssetTable
        tableData={tableData!}
        tableTitle="Asset Updates"
        tableAction={getSingleAssetView}
        searchFields={[
          { id: 'status', value: 'Status' },
          { id: 'contractNbr', value: 'Contract Number' },
          { id: 'serialNbr', value: 'Serial Number' },
          { id: 'productNbr', value: 'Product Number' },
        ]}
      />
      {/* <Row gutter={20} style={{ marginTop: '20px' }}>
        <Col span={8}>
          <Card>
            <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
              <b>Entitlements</b>
            </h1>
            <ul className="buttonsList">
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Break Fixes
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Software Update
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Parts Replacement
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service A
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service B
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service C
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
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
            <AssetMap yellowData={mapData!} height={576} />
          </Card>
        </Col>
      </Row> */}
    </>
  );
};

export default NCRClientHome;
