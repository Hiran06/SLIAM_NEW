/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */

import React, { useEffect, useState } from 'react';

import {
  Button,
  Card,
  Col,
  Empty,
  Input,
  Radio,
  RadioChangeEvent,
  Row,
  Select,
  Space,
  Tabs,
  TabsProps,
} from 'antd';
import { LatLngTuple } from 'leaflet';

import SingleAssetReconciliation from './SingleAssetReconciliation';
import AssetsService from '../../APIServices/AssetsService';
import states from '../../assets/dataStates';
import { AssetType } from '../../models/AssetType';
import { samplePinDataObj } from '../../models/PinDataType';
import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';
import { reconSite1, reconSite2 } from '../NCR/SingleAsset/SampleReconData';
import './AssetLocationHistory.scss';

interface AssetHistoryProps {
  mapData?: any;
  reconMapData?: any;
  mapHistoryData?: any;
  singleAsset?: any;
  tab?: string;
}

const AssetLocationHistory: React.FC<AssetHistoryProps> = ({
  mapData,
  reconMapData,
  mapHistoryData,
  singleAsset,
  tab,
}) => {
  const [moveHistory, setMoveHistory] = useState<any>([]);
  const [moveHistoryMap, setMoveHistoryMap] = useState<any>([]);
  const [showReconciliation, setShowReconciliation] = useState<boolean>(false);

  const convertGeotagData = (geotagPoint: string | undefined) => {
    const geotagPoint2 = geotagPoint || ['0', ' 0'];
    const latLon: LatLngTuple = [
      Number(geotagPoint2[0]),
      Number(geotagPoint2[1].substring(1)),
    ];
    return latLon;
  };
  const getAssetHistoryMapData = (sites: any) => {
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
        coords: convertGeotagData(assetsList[i].site?.geotag),
      });
    }
    setMoveHistoryMap(newAssetsList);
    return newAssetsList;
  };

  const getAssetHistory = async () => {
    try {
      const response = await AssetsService.getAssetHistory(
        singleAsset.id,
        '?locationUpdated=true'
      );
      setMoveHistory(response);
      getAssetHistoryMapData(response.data);
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    if (tab === 'location-history') {
      getAssetHistory();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab]);

  const [value, setValue] = useState(1);
  const onRadioChange = (e: RadioChangeEvent) => {
    setValue(e.target.value);
  };

  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <>
          <AssetMap
            // eslint-disable-next-line
            greenData={mapData!}
            redData={reconMapData!}
            blueData={moveHistoryMap!}
            height={721}
          />
        </>
      ),
    },
    {
      label: 'Table View',
      key: 'asset-services',
      children: (
        <>
          <MoveHistoryTable
            currentTableData={singleAsset!}
            pastTableData={moveHistory}
            reconData={[reconSite1, reconSite2]}
          />
        </>
      ),
    },
  ];
  return (
    <Card title="Location History">
      <div className="asset-location-history-tabs">
        <div className="asset-reconcile-location">
          {showReconciliation ? null : (
            <Button
              className="reconcileButton"
              type="primary"
              size="large"
              onClick={() => setShowReconciliation(true)}
            >
              Reconcile Assets
            </Button>
          )}
        </div>
      </div>
      <Row gutter={20} className="h-full">
        <Col span={showReconciliation ? 16 : 24}>
          <Tabs
            defaultActiveKey="1"
            items={moveHistoryItems}
            className="inner-tabs"
          />
          <br />
        </Col>
        <Col span={showReconciliation ? 8 : 0} style={{ marginTop: '70px' }}>
          {showReconciliation ? (
            <>
              <SingleAssetReconciliation
                reconAddress={[
                  reconMapData[0].address,
                  reconMapData[1].address,
                ]}
              />
              <div className="asset-resolve-reconciliation">
                <div className="asset-resolve-button">
                  <Button
                    type="primary"
                    className="resolveButton"
                    size="large"
                    onClick={() => setShowReconciliation(false)}
                  >
                    Resolve
                  </Button>
                </div>
              </div>
            </>
          ) : null}
        </Col>
      </Row>
    </Card>
  );
};

export default AssetLocationHistory;
