import React from 'react';

import { Card } from 'antd';

import AssetMap from '../AssetMap/AssetMap';
import { asset1MoveHistory } from '../NCR/SingleAsset/SampleAssetData/SampleAssets';

const AssetHistory = () => {
  const moveHistory = asset1MoveHistory;
  return (
    <Card title="Asset History">
      <AssetMap
        redData={moveHistory.reconLocations}
        blueData={moveHistory.pastLocations}
        greenData={moveHistory.currentLocation}
        height={576}
      />
    </Card>
  );
};

export default AssetHistory;
