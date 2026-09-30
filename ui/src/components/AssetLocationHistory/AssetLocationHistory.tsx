import { useState } from 'react';

import { EnvironmentOutlined, TableOutlined } from '@ant-design/icons';
import { Button, Space } from 'antd';

import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';

import './AssetLocationHistory.scss';
import { useUserPreferences } from '../../Context/UserPreferencesProvider';
import { useMoveHistory } from '../../hooks/queries/asset-list/useMoveHistory';
import { useNotificationWithIcon } from '../../hooks/useNotificationWithIcon';

interface AssetHistoryProps {
  singleAsset?: any;
}

type LocationHistoryView = 'table' | 'map';

const AssetLocationHistory = ({ singleAsset }: AssetHistoryProps) => {
  const { openNotificationWithIcon } = useNotificationWithIcon();
  const { pageSize: defaultPageSize } = useUserPreferences();
  const [view, setView] = useState<LocationHistoryView>('table');
  const page = 0;
  const pageSize = defaultPageSize;
  const {
    data: moveHistory,
    isLoading,
    error,
  } = useMoveHistory(singleAsset?.id, page, pageSize);

  if (error) {
    openNotificationWithIcon('error', 'Failed', 'Contract revert failed');
  }

  return (
    <div className="py-4">
      <div className="mb-2 flex justify-end">
        <Space.Compact>
          <Button
            type={view === 'table' ? 'primary' : 'default'}
            icon={<TableOutlined />}
            onClick={() => setView('table')}
          >
            Table View
          </Button>
          <Button
            type={view === 'map' ? 'primary' : 'default'}
            icon={<EnvironmentOutlined />}
            onClick={() => setView('map')}
          >
            Map View
          </Button>
        </Space.Compact>
      </div>
      {view === 'table' ? (
        <MoveHistoryTable
          isLoading={isLoading}
          pastTableData={moveHistory?.data}
          currentTableData={singleAsset!}
        />
      ) : (
        <div className="py-4">
          <AssetMap
            // eslint-disable-next-line
            redData={[singleAsset!]}
            currentSite={singleAsset}
            blueData={moveHistory?.data}
            height={721}
          />
        </div>
      )}
    </div>
  );
};

export default AssetLocationHistory;
