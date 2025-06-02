import React from 'react';

import { ExclamationCircleOutlined } from '@ant-design/icons';
import { Button, Modal, notification } from 'antd';

interface RetireAssetProps {
  singleAsset?: any;
  openRetireAssetModal?: any;
  setOpenRetireAssetModal?: any;
  pendingItems?: any;
}

const RetireAsset: React.FC<RetireAssetProps> = ({
  singleAsset,
  openRetireAssetModal,
  setOpenRetireAssetModal,
  pendingItems,
}) => {
  return (
    <Modal
      title="Retire Asset"
      open={openRetireAssetModal}
      onCancel={() => setOpenRetireAssetModal(false)}
      footer={[
        <Button
          key="back"
          size="large"
          onClick={() => setOpenRetireAssetModal(false)}
        >
          Cancel
        </Button>,
      ]}
    >
      <div>
        <h1 style={{ fontSize: '15px' }}>
          <ExclamationCircleOutlined
            style={{ marginRight: '10px', color: 'red' }}
          />
          Are you sure you want to Remove these ATM(s)? This action will remove
          the selected ATMs and all associated information from the ledger. This
          action cannot be undone!
        </h1>
      </div>
    </Modal>
  );
};

export default RetireAsset;
