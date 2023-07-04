import React, { useEffect } from 'react';

import { SmileOutlined } from '@ant-design/icons';
import { ExclamationCircleOutlined } from '@ant-design/icons/lib/icons';
import { Card, Collapse, List, Alert, Tag, Button, Result } from 'antd';

import './AssetActions.scss';
import { AssetType } from '../../models/AssetType';
import { convertDate } from '../../utils/ConvertDate';

interface AssetActionsProps {
  assetID?: string;
  singleAsset?: AssetType;
}

const AssetActions: React.FC<AssetActionsProps> = ({
  assetID,
  singleAsset,
}) => {
  const [actions, setAction] = React.useState<any>([]);

  const handleActions = () => {
    const data: any = [];
    if (singleAsset?.missingAttributes) {
      data.push({
        id: '1',
        title: 'Missing Attributes',
        description: 'The following mandatory fields are missing data.',
        data: singleAsset?.missingAttributes,
      });
    }
    if (singleAsset?.locationMismatched) {
      data.push({
        id: '2',
        title: 'Location Mismatch',
        description: 'The following assets address is missing.',
      });
    }
    if (singleAsset?.requireContract) {
      data.push({
        id: '2',
        title: 'Require New Contract',
        description: 'The following asset requires a new contract.',
      });
    }
    // if (singleAsset?.serviceMismatched) {
    //   data.push({
    //     id: '3',
    //     title: 'Entitlement Mismatch',
    //     description: 'This Asset has a entitlement mismatch.',
    //   });
    // }
    if (singleAsset?.newLocationScan) {
      data.push({
        id: '4',
        title: 'New Location Scanned',
        description: `Lat: ${singleAsset?.scanLatitude} Lng: ${
          singleAsset?.scanLongitude
        } at ${convertDate(singleAsset?.lastScannedTimeStamp)}`,
      });
    }
    return data;
  };

  useEffect(() => {
    const data = handleActions();
    setAction(data);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [singleAsset]);

  return (
    <Card title="Asset Actions" className="asset-actions">
      {actions.length !== 0 ? (
        <List
          dataSource={actions}
          renderItem={(item: any) => (
            <List.Item className="action-item" key={item.title}>
              <p className="action-required">
                <Tag color="red">
                  [Action Required] <ExclamationCircleOutlined />
                </Tag>
              </p>
              <p className="action-title">{item.title}</p>
              <p className="action-description">{item.description}</p>
              <div className="action-atts">
                {typeof item.data !== 'boolean'
                  ? item?.data?.map((action: any) => (
                      <Alert
                        className="action-missing"
                        key={`${item.title}-${action}`}
                        message={action}
                        type="error"
                        showIcon
                      />
                    ))
                  : // <Alert
                    //   className="action-missing"
                    //   key={`${item.id}-${item.data}`}
                    //   message={item.data}
                    //   type="error"
                    //   showIcon
                    // />
                    null}
              </div>
            </List.Item>
          )}
        />
      ) : (
        <Result
          icon={false}
          title="Great, no pending actions for this asset!"
        />
      )}
    </Card>
  );
};

export default AssetActions;
