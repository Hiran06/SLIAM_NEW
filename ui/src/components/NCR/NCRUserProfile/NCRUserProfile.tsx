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

import { axiosPrivate } from '../../../api/axios';
import uploadIcon from '../../../assets/images/upload-icon.png';
import * as ROUTES from '../../../Routes/Routes';

const NCRUserProfile = () => {
  const [itemDisabled, setItemDisabled] = useState<boolean>(true);
  const userData = sessionStorage.getItem('user');
  const [user, setUser] = useState<any>(userData ? JSON.parse(userData) : null);

  const checkPassword = (str: string) => {
    const uppercase = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';
    const lowercase = 'abcdefghijklmnopqrstuvwxyz';
    const special = '!@#$%^&*()+-_[]{}?/.,<>`~';

    if (str.length < 8) {
      return false;
    }
    for (let i = 0; i < str.length; i += 1) {
      if (
        !(
          uppercase.includes(str[i]) ||
          lowercase.includes(str[i]) ||
          special.includes(str[i])
        )
      ) {
        return false;
      }
    }
    return true;
  };

  const updateUserPassword = async (passwordData: any) => {
    console.log('update password');
    try {
      if (checkPassword(passwordData)) {
        axiosPrivate({
          method: 'PATCH',
          url: `/users/${user}/reset-credential`,
          data: passwordData,
        }).then((response) => {
          console.log(response);
        });
      } else {
        throw new Error(
          'Password must include at least one uppercase, one lowercase, one special character, and be at least 8 characters long'
        );
      }
    } catch (error) {
      console.log(error);
    }
  };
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
              <b>Name: </b> {user?.given_name.concat(' ', user?.family_name)}
            </li>
            <li>
              <b>Username: </b> {user?.preferred_username}
            </li>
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
              <Input
                value={user?.given_name.concat(' ', user?.family_name)}
                disabled={itemDisabled}
              />
            </li>
            <li>Email</li>
            <li>
              <Input value={user?.preferred_username} disabled={itemDisabled} />
            </li>
            <li>Password</li>
            <li>
              <Input placeholder="Enter New Password" disabled={itemDisabled} />
            </li>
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
