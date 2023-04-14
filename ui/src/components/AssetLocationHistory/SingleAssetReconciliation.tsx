/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */

import React, { useEffect, useState } from 'react';

import {
  Button,
  Card,
  Input,
  Radio,
  RadioChangeEvent,
  Select,
  Space,
} from 'antd';

import states from '../../assets/dataStates';
import './SingleAssetReconciliation.scss';

interface ReconciliationProps {
  reconAddress: string[];
}

const SingleAssetReconciliation: React.FC<ReconciliationProps> = ({
  reconAddress,
}) => {
  const [value, setValue] = useState(1);
  const onRadioChange = (e: RadioChangeEvent) => {
    setValue(e.target.value);
  };
  return (
    <Card title="Reconcile Assets">
      <ul className="recon-props-list">
        <li>
          <p>
            <span>Logged Address: {reconAddress[0]}</span>
          </p>
        </li>
        <li>
          <p>
            <span>Reported Address: {reconAddress[1]}</span>
          </p>
        </li>
        <li>
          <Radio.Group onChange={onRadioChange} value={value}>
            <Space direction="vertical">
              <Radio value={1} style={{ fontSize: 'large' }}>
                Set asset address to Logged Address
                <p style={{ fontSize: 'small', color: '#575757' }}>
                  Set address to {reconAddress[0]}
                </p>
              </Radio>
              <Radio value={2} style={{ fontSize: 'large' }}>
                Set asset address to Reported Address
                <p style={{ fontSize: 'small', color: '#575757' }}>
                  Set address to {reconAddress[1]}
                </p>
              </Radio>
              <Radio value={3} style={{ fontSize: 'large' }}>
                Set new asset address
                <p style={{ fontSize: 'small', color: '#575757' }}>
                  Enter new address:
                  <ul>
                    <li>
                      <Input
                        style={{ width: '49.3%', marginRight: '5px' }}
                        placeholder="Address Line 1"
                      />
                      <Input
                        style={{ width: '49.3%' }}
                        placeholder="Address Line 2"
                      />
                    </li>
                    <li>
                      <Input
                        style={{ width: '32.5%', marginRight: '5px' }}
                        placeholder="City"
                      />
                      <Select
                        placeholder="State"
                        style={{ width: '32.5%', marginRight: '5px' }}
                      >
                        {states.map((state: any) => (
                          <Select.Option
                            key={state.abbreviation}
                            value={state.abbreviation}
                          >
                            {state.name}
                          </Select.Option>
                        ))}
                      </Select>
                      <Input style={{ width: '32.5%' }} placeholder="Zip" />
                    </li>
                    <li>
                      <Input placeholder="Country" />
                    </li>
                  </ul>
                </p>
              </Radio>
              <Radio value={4} style={{ fontSize: 'large' }}>
                Add additional asset
                <p style={{ fontSize: 'small', color: '#575757' }}>
                  Add a new asset in either location
                </p>
              </Radio>
            </Space>
          </Radio.Group>
        </li>
      </ul>
    </Card>
  );
};

export default SingleAssetReconciliation;
