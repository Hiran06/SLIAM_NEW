/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */

import React, { useEffect, useState } from 'react';

import { Card, Empty, Tabs, TabsProps } from 'antd';
import { LatLngTuple } from 'leaflet';

import AssetsService from '../../APIServices/AssetsService';
import { AssetType } from '../../models/AssetType';
import { samplePinDataObj } from '../../models/PinDataType';
import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';

interface AssetHistoryProps {
  mapData?: any;
  mapHistoryData?: any;
  singleAsset?: any;
  tab?: string;
}

const AssetLocationHistory: React.FC<AssetHistoryProps> = ({
  mapData,
  mapHistoryData,
  singleAsset,
  tab,
}) => {
  const [moveHistory, setMoveHistory] = useState<any>([]);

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

  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <>
          <AssetMap
            // eslint-disable-next-line
            greenData={[singleAsset!]}
            blueData={moveHistory}
            height={576}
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
          />
        </>
      ),
    },
  ];
  return (
    <Card title="Location History">
      <Tabs
        defaultActiveKey="1"
        items={moveHistoryItems}
        className="inner-tabs"
      />
      <br />
    </Card>
  );
};

export default AssetLocationHistory;
