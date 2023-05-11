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
  const [newPass, setNewPass] = useState<any>();
  const [newFirstName, setNewFirstName] = useState<any>();
  const [newLastName, setNewLastName] = useState<any>();
  const [newUsername, setNewUsername] = useState<any>();
  const errRef = useRef<HTMLParagraphElement>(null);
  const [errMsg, setErrMsg] = useState<string>('');

  const checkPassword = (str: string) => {
    const uppercase = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';
    const lowercase = 'abcdefghijklmnopqrstuvwxyz';
    const number = '1234567890';
    const special = '!@#$%^&*()+-_[]{}?/.,<>`~';
    let containsUpper = false;
    let containsLower = false;
    let containsNumber = false;
    let containsSpecial = false;

    if (str.length < 8) {
      return false;
    }
    for (let i = 0; i < str.length; i += 1) {
      if (uppercase.includes(str[i])) {
        containsUpper = true;
      }
      if (lowercase.includes(str[i])) {
        containsLower = true;
      }
      if (number.includes(str[i])) {
        containsNumber = true;
      }
      if (special.includes(str[i])) {
        containsSpecial = true;
      }
    }
    if (containsUpper && containsLower && containsNumber && containsSpecial) {
      return true;
    }
    return false;
  };

  const updateUserPassword = async (passwordData: any) => {
    console.log('update password');
    try {
      if (checkPassword(passwordData)) {
        axiosPrivate({
          method: 'PATCH',
          url: `/users/reset-credential`,
          data: passwordData,
        }).then((response) => {
          console.log(response);
        });
        setErrMsg('');
      } else {
        setErrMsg(
          'Password must include at least one uppercase, one lowercase, one number, one special character, and be at least 8 characters long'
        );
        errRef.current?.focus();
        throw new Error(
          'Password must include at least one uppercase, one lowercase, one number, one special character, and be at least 8 characters long'
        );
      }
    } catch (error) {
      console.log(error);
    }
  };

  const updateUserCredentials = async (
    firstNameData: any,
    lastNameData: any,
    usernameData: any,
    passwordData: any
  ) => {
    try {
      axiosPrivate({
        method: 'PUT',
        url: `users/${user}`,
        data: {
          firstName: firstNameData || user?.given_name,
          lastName: lastNameData || user?.family_name,
          email: usernameData || user?.preferred_username,
        },
      }).then((response) => {
        console.log(response);
      });
      setErrMsg('');
      if (passwordData) {
        updateUserPassword(passwordData);
      }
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
            <li>First Name</li>
            <li>
              <Input
                value={user?.given_name}
                disabled={itemDisabled}
                onChange={(e) => setNewFirstName(e.target.value)}
              />
            </li>
            <li>Last Name</li>
            <li>
              <Input
                value={user?.family_name}
                disabled={itemDisabled}
                onChange={(e) => setNewLastName(e.target.value)}
              />
            </li>
            <li>Email</li>
            <li>
              <Input
                value={user?.preferred_username}
                disabled={itemDisabled}
                onChange={(e) => setNewUsername(e.target.value)}
              />
            </li>
            <li>Password</li>
            <li>
              <p
                ref={errRef}
                className={errMsg ? 'text-red-400' : 'hidden'}
                aria-live="assertive"
              >
                {errMsg}
              </p>
              <Input
                placeholder="Enter New Password"
                disabled={itemDisabled}
                onChange={(e) => setNewPass(e.target.value)}
              />
            </li>
          </ul>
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
                      newUsername,
                      newPass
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

export default NCRUserProfile;
