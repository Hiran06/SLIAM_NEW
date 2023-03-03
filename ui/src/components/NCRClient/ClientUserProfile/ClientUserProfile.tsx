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
import './ClientUserProfile.scss';
import Title from 'antd/lib/typography/Title';
import { Link } from 'react-router-dom';

import uploadIcon from '../../../assets/images/upload-icon.png';
import * as ROUTES from '../../../Routes/Routes';

const ClientUserProfile = () => {
  const [itemDisabled, setItemDisabled] = useState<boolean>(true);
  return (
    <Row gutter={16} className="h-full">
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
          <Avatar size={200} icon={<UserOutlined />} />

          <ul style={{ marginTop: '20px' }} className="UserPropsList">
            <li>
              <b>Name: </b> James Smith
            </li>
            <li>
              <b>Email: </b> james@thebank.com
            </li>
            <li>
              <b>Password: </b> ******
            </li>
            <li>
              <b>Phone: </b> (123) 456-7890
            </li>
          </ul>
          <Button
            type="primary"
            size="middle"
            style={{ marginLeft: '175px' }}
            disabled={!itemDisabled}
            onClick={() => setItemDisabled(false)}
          >
            Update Info
          </Button>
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
              marginBottom: '133px',
            }}
          >
            <li>Name</li>
            <li>
              <Input value="James Smith" disabled={itemDisabled} />
            </li>
            <li>Email</li>
            <li>
              <Input value="james@thebank.com" disabled={itemDisabled} />
            </li>
            <li>Password</li>
            <li>
              <Input value="******" disabled={itemDisabled} />
            </li>
            <li>Phone</li>
            <li>
              <Input value="(123) 456-7890" disabled={itemDisabled} />
            </li>
          </ul>
          <Button
            type="primary"
            size="middle"
            style={{ marginLeft: '400px' }}
            disabled={itemDisabled}
            onClick={() => setItemDisabled(true)}
          >
            Save
          </Button>
        </Card>
      </Col>
    </Row>
  );
};

export default ClientUserProfile;
