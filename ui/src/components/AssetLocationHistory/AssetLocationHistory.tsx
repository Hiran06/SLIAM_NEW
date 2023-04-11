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
import './AssetLocationHistory.scss';

interface AssetHistoryProps {
  singleAsset?: any;
  tab?: string;
}

const AssetLocationHistory: React.FC<AssetHistoryProps> = ({
  singleAsset,
  tab,
}) => {
  const [moveHistory, setMoveHistory] = useState<any>([]);
  const [showReconciliation, setShowReconciliation] = useState<boolean>(false);

  const getAssetHistory = async () => {
    try {
      const response = await AssetsService.getAssetHistory(
        singleAsset.id,
        '?locationUpdated=true'
      );
      setMoveHistory(response);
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
          {singleAsset.site.siteStatus === 'LocationMismatch' ||
          singleAsset.site.siteStatus === 'UnVerified' ? (
            <AssetMap
              // eslint-disable-next-line
              redData={[singleAsset!]}
              blueData={moveHistory}
              height={721}
            />
          ) : (
            <AssetMap
              // eslint-disable-next-line
              greenData={[singleAsset!]}
              blueData={moveHistory}
              height={721}
            />
          )}
        </>
      ),
    },
    {
      label: 'Table View',
      key: 'asset-services',
      children: (
        <>
          {singleAsset.site.siteStatus === 'LocationMismatch' ||
          singleAsset.site.siteStatus === 'UnVerified' ? (
            <MoveHistoryTable
              pastTableData={moveHistory}
              reconData={[singleAsset.site!]}
            />
          ) : (
            <MoveHistoryTable
              pastTableData={moveHistory}
              currentTableData={singleAsset!}
            />
          )}
        </>
      ),
    },
  ];
  return (
    <Card title="Location History">
      <Row gutter={20} className="h-full">
        <Col span={24}>
          <Tabs
            defaultActiveKey="1"
            items={moveHistoryItems}
            className="inner-tabs"
          />
        </Col>
      </Row>
    </Card>
  );
};

export default AssetLocationHistory;
