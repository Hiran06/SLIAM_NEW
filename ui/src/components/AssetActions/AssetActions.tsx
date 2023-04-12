import React, { useEffect } from 'react';

import { SmileOutlined } from '@ant-design/icons';
import { Card, Collapse, List, Alert, Tag, Button, Result } from 'antd';

import './AssetActions.scss';
import { AssetType } from '../../models/AssetType';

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
        description:
          'The following mandatory fields are missing data, please update them before proceeding',
        data: singleAsset?.missingAttributes,
      });
    }
    if (singleAsset?.mismatchedContractNos) {
      data.push({
        id: '2',
        title: 'Contract Number Mismatch',
        description:
          'The following contract number is incorrect, please update before proceeding',
        data: singleAsset?.mismatchedContractNos,
      });
    }
    if (singleAsset?.serviceMismatched) {
      data.push({
        id: '3',
        title: 'Service Mismatch',
        description:
          'The following service is incorrect, please update before proceeding',
        data: singleAsset?.serviceMismatched,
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
                <Tag color="red">[Action Required]</Tag>
              </p>
              <p className="action-title">{item.title}</p>
              <p className="action-description">{item.description}</p>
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
            </List.Item>
          )}
        />
      ) : (
        <Result
          icon={<SmileOutlined />}
          title="Great, no pending actions for this asset!"
        />
      )}
    </Card>
  );
};

export default AssetActions;
