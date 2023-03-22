import React, { useEffect, useState } from 'react';

import { Button, Card, Col, Divider, Row, Space, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { LatLngTuple } from 'leaflet';
import { useNavigate } from 'react-router-dom';

import './NCRClientHome.scss';

import AssetsService from '../../../APIServices/AssetsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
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
import AssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import ClientAssets from '../ClientAssets/ClientAssets';

const NCRClientHome = () => {
  const { singleClient } = useClient();
  const [assetLength, setAssetLength] = useState(0);
  const [assetPending, setAssetPending] = useState(0);
  const [assetChanges, setAssetChanges] = useState(0);
  const navigate = useNavigate();

  const [mapData, setMapData] =
    useState<samplePinDataObj[]>(sampleBreakFixData1);
  const [tableData, setTableData] = useState<AssetType[]>();

  const fetchAssetByStatus = async (status: string) => {
    try {
      // /assets?status=PendingApproval&page=0&size=5
      const response = await AssetsService.getAssetsByStatus(status);
      if (status === 'Pending') {
        setAssetPending(response.data.length);
      }
      setTableData(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets();
      setAssetLength(response.data.length);
      fetchAssetByStatus('PendingApproval');
    } catch (error: any) {
      setTableData([]);
      console.log(error);
    }
  };

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
  };

  // const columns: ColumnsType<AssetType> = [
  //   // {
  //   //   title: 'Item Instance',
  //   //   dataIndex: 'itemInstance',
  //   //   key: 'itemInstance',
  //   //   render: (text) => <p>{text}</p>,
  //   // },
  //   {
  //     title: 'Product ID',
  //     dataIndex: 'productId',
  //     key: 'productId',
  //   },
  //   {
  //     title: 'Manufacturer',
  //     dataIndex: 'manufacturer',
  //     key: 'manufacturer',
  //   },

  //   {
  //     title: 'Serial Number',
  //     dataIndex: 'serialNbr',
  //     key: 'serialNbr',
  //   },
  //   // {
  //   //   title: 'Software Key Id',
  //   //   dataIndex: 'softwareKeyId',
  //   //   key: 'softwareKeyId',
  //   // },

  //   // {
  //   //   title: 'Geotag',
  //   //   dataIndex: 'geotag',
  //   //   key: 'geotag',
  //   // },

  //   {
  //     title: 'Contract',
  //     dataIndex: 'contract',
  //     key: 'contract',
  //     render: (text, { contracts, id }) => {
  //       return contracts?.map((contract) => {
  //         return (
  //           <Tag color="blue" key={id}>
  //             {contract.contractNbr}
  //           </Tag>
  //         );
  //       });
  //     },
  //   },
  //   {
  //     title: 'Created At',
  //     dataIndex: 'createdAt',
  //     key: 'createdAt',
  //     render: (time) => {
  //       const datetime = new Date(time);
  //       return datetime.toLocaleDateString();
  //     },
  //   },
  //   {
  //     title: 'Updated At',
  //     dataIndex: 'updatedAt',
  //     key: 'updatedAt',
  //     render: (time) => {
  //       const datetime = new Date(time);
  //       return datetime.toLocaleDateString();
  //     },
  //   },
  //   {
  //     title: 'Status',
  //     key: 'status',
  //     dataIndex: 'status',
  //     render: (text, { status }) => {
  //       let color = 'green';
  //       if (status === 'Pending') {
  //         color = 'blue';
  //       }
  //       if (status === 'Rejected') {
  //         color = 'volcano';
  //       }
  //       if (status === 'service change') {
  //         color = 'yellow';
  //       }
  //       return (
  //         <Tag color={color} key={status}>
  //           {text}
  //         </Tag>
  //       );
  //     },
  //   },
  //   {
  //     title: 'Is Retired',
  //     dataIndex: 'retired',
  //     key: 'retired',
  //     render: (text, { retired, id }) => {
  //       let color = 'green';
  //       const retiredText = retired ? 'Retired' : 'Not Retired';
  //       if (retired === true) {
  //         color = 'volcano';
  //       }
  //       return (
  //         <Tag color={color} key={id}>
  //           {retiredText}
  //         </Tag>
  //       );
  //     },
  //   },
  //   {
  //     title: 'Active',
  //     dataIndex: 'active',
  //     key: 'active',
  //     render: (text, { active, id }) => {
  //       let color = 'green';
  //       const activeText = active ? 'Active' : 'Inactive';
  //       if (active === false) {
  //         color = 'volcano';
  //       }
  //       return (
  //         <Tag color={color} key={id}>
  //           {activeText}
  //         </Tag>
  //       );
  //     },
  //   },
  //   {
  //     title: 'Action',
  //     key: 'action',
  //     render: (_, record) => (
  //       <Space size="middle">
  //         <Button
  //           type="primary"
  //           size="small"
  //           onClick={() => getSingleAssetView(record.id!)}
  //         >
  //           View
  //         </Button>
  //       </Space>
  //     ),
  //   },
  // ];

  useEffect(() => {
    fetchAssetTableData();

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
      <br />
      <NCRAssetTable
        tableData={tableData!}
        tableTitle="Asset Updates"
        tableAction={getSingleAssetView}
      />
      <Row gutter={20} style={{ marginTop: '20px' }}>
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
                    setMapData(sampleBreakFixData1);
                  }}
                >
                  <b>
                    {}
                    {sampleBreakFixData1.length.toString().concat(' ')}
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
                    setMapData(sampleSoftwareUpdateData1);
                  }}
                >
                  <b>
                    {}
                    {sampleSoftwareUpdateData1.length.toString().concat(' ')}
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
                    setMapData(samplePartsReplacementData1);
                  }}
                >
                  <b>
                    {}
                    {samplePartsReplacementData1.length.toString().concat(' ')}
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
                    setMapData(sampleServiceAData1);
                  }}
                >
                  <b>
                    {}
                    {sampleServiceAData1.length.toString().concat(' ')}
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
                    setMapData(sampleServiceBData1);
                  }}
                >
                  <b>
                    {}
                    {sampleServiceBData1.length.toString().concat(' ')}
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
                    setMapData(sampleServiceCData1);
                  }}
                >
                  <b>
                    {}
                    {sampleServiceCData1.length.toString().concat(' ')}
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
                    setMapData(sampleServiceDData1);
                  }}
                >
                  <b>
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
            <AssetMap redData={mapData} height={576} />
          </Card>
        </Col>
      </Row>
    </>
  );
};

export default NCRClientHome;
