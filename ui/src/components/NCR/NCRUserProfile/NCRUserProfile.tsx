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
  Menu,
  MenuProps,
} from 'antd';
import './NCRUserProfile.scss';
import Title from 'antd/lib/typography/Title';
import { Link } from 'react-router-dom';

import uploadIcon from '../../../assets/images/upload-icon.png';
import * as ROUTES from '../../../Routes/Routes';

const NCRUserProfile = () => {
  const [itemDisabled, setItemDisabled] = useState<boolean>(true);
  const userData = sessionStorage.getItem('user');
  const [user, setUser] = useState<any>(userData ? JSON.parse(userData) : null);
  return (
    <Row gutter={16}>
      <Col span={8}>
        <Card
          title={
            <Title
              style={{
                fontSize: 'xx-large',
                color: '#5a5a5a',
                marginTop: '25px',
                marginLeft: '15px',
              }}
            >
              User Info
            </Title>
          }
          id="ContractProps"
        >
          <Avatar size={100} icon={<UserOutlined />} />
          <ul className="user-props-list">
            <li>
              <b>Name: </b> {user?.name}
            </li>
            {/* <li>
              <b>Email: </b> james@ncr.com
            </li>
            <li>
              <b>Password: </b> ******
            </li>
            <li>
              <b>Phone: </b> (123) 456-7890
            </li> */}
          </ul>
        </Card>
      </Col>
      <Col span={16}>
        <Card
          title={
            <Title
              style={{
                fontSize: 'xx-large',
                color: '#5a5a5a',
                marginTop: '25px',
                marginLeft: '15px',
              }}
            >
              Update Info
            </Title>
          }
          id="UpdateProps"
        >
          <ul
            style={{
              marginBottom: '20px',
            }}
          >
            <li>Name</li>
            <li>
              <Input value={user?.name} disabled={itemDisabled} />
            </li>
            {/* <li>Email</li>
            <li>
              <Input value="james@ncr.com" disabled={itemDisabled} />
            </li>
            <li>Password</li>
            <li>
              <Input value="******" disabled={itemDisabled} />
            </li>
            <li>Phone</li>
            <li>
              <Input value="(123) 456-7890" disabled={itemDisabled} />
            </li> */}
          </ul>
          <Button
            type="primary"
            size="middle"
            onClick={() => setItemDisabled(!itemDisabled)}
          >
            {itemDisabled ? 'Update Info' : 'Save'}
          </Button>
        </Card>
      </Col>
    </Row>
  );
};

export default NCRUserProfile;
