import React, { useState } from 'react';

import { UserOutlined } from '@ant-design/icons';
import {
  Row,
  Col,
  Breadcrumb,
  Card,
  Avatar,
  Button,
  Input,
  RadioChangeEvent,
  Radio,
} from 'antd';

import './NCRUserProfile.scss';
import uploadIcon from '../../../assets/images/upload-icon.png';

const NCRUserProfile = () => {
  const [value, setValue] = useState(1);
  const onChange = (e: RadioChangeEvent) => {
    console.log('radio checked', e.target.value);
    setValue(e.target.value);
  };
  const toggleUpdate = (showInput: boolean) => {
    const contractProps = document.getElementById('ContractProps')!;
    const updateProps = document.getElementById('UpdateProps')!;

    if (showInput) {
      contractProps.style.display = 'none';
      updateProps.style.display = 'block';
    } else {
      contractProps.style.display = 'block';
      updateProps.style.display = 'none';
    }
  };
  return (
    <Row gutter={16} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={24}>
            <Breadcrumb>
              <Breadcrumb.Item>Home</Breadcrumb.Item>
              <Breadcrumb.Item>User Profile</Breadcrumb.Item>
            </Breadcrumb>
            <h1 className="myProfileHeader">My Profile</h1>
            <Card id="ContractProps">
              <div>
                <h1
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                  }}
                >
                  <b>My Info</b>
                </h1>
                <Avatar size={200} icon={<UserOutlined />} />
              </div>

              <ul style={{ marginTop: '20px' }} className="UserPropsList">
                <li>
                  <b>Name: </b> James Smith
                </li>
                <li>
                  <b>ID: </b> 123456
                </li>
                <li>
                  <b>Email: </b> james@ncr.com
                </li>
                <li>
                  <b>Password: </b> ******
                </li>
                <li>
                  <b>Customer: </b> N/A
                </li>
                <li>
                  <b>Phone: </b> (123) 456-7890
                </li>
                <li>
                  <b>Account Created: </b> 2023-01-01
                </li>
                <li>
                  <b>Last Updated: </b> 2023-02-23
                </li>
                <li>
                  <b>Active: </b> True
                </li>
              </ul>
              <Button
                type="primary"
                size="middle"
                style={{ marginLeft: '175px' }}
                onClick={() => toggleUpdate(true)}
              >
                Update Info
              </Button>
            </Card>
            <Card
              className="updateProps"
              id="UpdateProps"
              style={{ marginTop: '20px' }}
            >
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Update Info</b>
              </h1>
              <ul className="UpdatePropsList">
                <li>Name</li>
                <li>
                  <Input value="James Smith" />
                </li>
                <li>Email</li>
                <li>
                  <Input value="james@ncr.com" />
                </li>
                <li>Password</li>
                <li>
                  <Input value="******" />
                </li>
                <li>Customer</li>
                <li>
                  <Input value="N/A" />
                </li>
                <li>Phone</li>
                <li>
                  <Input value="(123) 456-7890" />
                </li>
                <li>Active</li>
                <li>
                  <Radio.Group onChange={onChange} value={value}>
                    <Radio value={1}>True</Radio>
                    <Radio value={2}>False</Radio>
                  </Radio.Group>
                </li>
              </ul>
              <Button
                type="primary"
                size="middle"
                style={{ marginLeft: '175px' }}
                onClick={() => toggleUpdate(false)}
              >
                Save
              </Button>
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default NCRUserProfile;
