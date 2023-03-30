import React, { useEffect, useState } from 'react';

import { Card, Empty, Tabs, TabsProps } from 'antd';

import AssetsService from '../../APIServices/AssetsService';
import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';
import { moveHistory1 } from '../NCR/SingleAsset/SampleMoveHistory';

interface AssetHistoryProps {
  mapData?: any;
  mapHistoryData?: any;
  singleAsset?: any;
}

const AssetLocationHistory: React.FC<AssetHistoryProps> = ({
  mapData,
  mapHistoryData,
  singleAsset,
}) => {
  const [moveHistory, setMoveHistory] = useState<any>([]);
  const getAssetHistory = async () => {
    try {
      const response = AssetsService.getAssetHistory(
        singleAsset.id,
        '?locationUpdated=true'
      );
      setMoveHistory(response);
      console.log(response, 'hsitory');
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    getAssetHistory();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <>
          {mapData?.length > 0 ? (
            <AssetMap
              // eslint-disable-next-line
              greenData={mapData!}
              blueData={mapHistoryData!}
              height={576}
            />
          ) : (
            <Empty
              image={Empty.PRESENTED_IMAGE_SIMPLE}
              description="No assets found"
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
      <Tabs defaultActiveKey="1" items={moveHistoryItems} />
      <br />
    </Card>
  );
};

export default AssetLocationHistory;
