import React, { useRef, useState } from 'react';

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
  Form,
} from 'antd';
import './ClientUserProfile.scss';
import Title from 'antd/lib/typography/Title';
import { Link } from 'react-router-dom';

import { axiosPrivate } from '../../../api/axios';
import uploadIcon from '../../../assets/images/upload-icon.png';
import * as ROUTES from '../../../Routes/Routes';

const ClientUserProfile = () => {
  const [itemDisabled, setItemDisabled] = useState<boolean>(true);
  const userData = sessionStorage.getItem('user');
  const [user, setUser] = useState<any>(userData ? JSON.parse(userData) : null);
  const [newFirstName, setNewFirstName] = useState<any>();
  const [newLastName, setNewLastName] = useState<any>();
  const [newUsername, setNewUsername] = useState<any>();

  const updateUserCredentials = async (
    firstNameData: any,
    lastNameData: any,
    usernameData: any
  ) => {
    try {
      axiosPrivate({
        method: 'PUT',
        url: `users/${user.sub}`,
        data: {
          firstName: firstNameData || user?.given_name,
          lastName: lastNameData || user?.family_name,
          email: usernameData || user?.preferred_username,
        },
      }).then((response) => {
        console.log(response);
      });
      setItemDisabled(!itemDisabled);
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
                marginBottom: '30px',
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
          <Form layout="vertical">
            <Form.Item label="First Name">
              <Input
                placeholder={user?.given_name}
                disabled={itemDisabled}
                onChange={(e) => setNewFirstName(e.target.value)}
              />
            </Form.Item>
            <Form.Item label="Last Name">
              <Input
                placeholder={user?.family_name}
                disabled={itemDisabled}
                onChange={(e) => setNewLastName(e.target.value)}
              />
            </Form.Item>
            <Form.Item label="Username or Email">
              <Input
                placeholder={user?.preferred_username}
                disabled={itemDisabled}
                onChange={(e) => setNewUsername(e.target.value)}
              />
            </Form.Item>
          </Form>
          <Button
            type="primary"
            size="middle"
            onClick={
              itemDisabled
                ? () => setItemDisabled(!itemDisabled)
                : () =>
                    updateUserCredentials(
                      newFirstName,
                      newLastName,
                      newUsername
                    )
            }
          >
            {itemDisabled ? 'Update Info' : 'Save'}
          </Button>
        </Card>
      </Col>
    </Row>
  );
};

export default ClientUserProfile;
