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

const ClientUserProfileAccountInfo = () => {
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
              Account Info
            </Title>
          }
          style={{ marginTop: '119px' }}
          id="ContractProps"
        >
          <ul className="user-props-list">
            <li>
              <b>User ID: </b> 123456
            </li>
            <li>
              <b>Customer: </b> The Bank
            </li>
            <li>
              <b>Account Created: </b> 2022-01-01
            </li>
            <li>
              <b>Last Updated: </b> 2023-02-20
            </li>
            <li>
              <b>Active: </b> True
            </li>
          </ul>
        </Card>
      </Col>
    </Row>
  );
};

export default ClientUserProfileAccountInfo;
