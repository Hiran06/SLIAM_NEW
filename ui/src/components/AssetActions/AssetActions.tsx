import React from 'react';

import { Card, Collapse } from 'antd';

const AssetActions: React.FC = () => {
  return (
    <Card title="Asset Actions">
      <Collapse>
        <Collapse.Panel
          header="Asset has shown to have missing fields: "
          key="1"
        >
          <p>Address:</p>
          <p>Service:</p>
        </Collapse.Panel>
      </Collapse>
    </Card>
  );
};

export default AssetActions;
