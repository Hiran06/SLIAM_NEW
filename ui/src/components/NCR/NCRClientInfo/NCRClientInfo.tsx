import React, { useEffect, useState } from 'react';

import {
  Breadcrumb,
  Button,
  Card,
  Col,
  Input,
  Radio,
  RadioChangeEvent,
  Row,
  Select,
  Table,
} from 'antd';
import { LatLngTuple } from 'leaflet';
import './NCRClientInfo.scss';
import { useNavigate } from 'react-router-dom';

import { customer1, customer1Locations } from './SampleClient/SampleClientData';
import SitesTable from './SitesTable';
import states from '../../../assets/dataStates';
import AssetMap from '../../AssetMap/AssetMap';
import {
  sampleBreakFixData,
  samplePinDataObj,
} from '../../AssetMap/SampleData';

const NCRClientInfoProps = () => {
  const singleCustomerInfo = customer1;

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <h1 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
          <b>Client Information</b>
        </h1>
        <ul>
          <li>
            <b>ID:</b> {singleCustomerInfo.id}
          </li>
          <li>
            <b>Customer Number:</b> {singleCustomerInfo.customerNo}
          </li>
          <li>
            <b>Customer Name:</b> {singleCustomerInfo.customerName}
          </li>
          <li>
            <b>Created:</b> {singleCustomerInfo.createdAt}
          </li>
          <li>
            <b>Updated:</b> {singleCustomerInfo.updatedAt}
          </li>
          <li>
            <b>Active:</b> {singleCustomerInfo.isactive.toString()}
          </li>
        </ul>
      </Col>
    </Row>
  );
};

const NCRClientInfoUpdateProps = () => {
  const [value, setValue] = useState(1);
  const singleCustomerInfo = customer1;

  const onChange = (e: RadioChangeEvent) => {
    setValue(e.target.value);
  };
  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <h1 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
          <b>Update Information</b>
        </h1>
        <ul style={{ marginBottom: '38px' }}>
          <li>
            <b>ID:</b>
          </li>
          <li>
            <Input value={singleCustomerInfo.id} />
          </li>
          <li>
            <b>Customer Number:</b>
          </li>
          <li>
            <Input value={singleCustomerInfo.customerNo} />
          </li>
          <li>
            <b>Customer Name:</b>
          </li>
          <li>
            <Input value={singleCustomerInfo.customerName} />
          </li>
          <li>
            <b>Contact Name:</b>
          </li>
          <li>
            <Input value={singleCustomerInfo.contactName} />
          </li>
          <li>
            <b>Primary Email:</b>
          </li>
          <li>
            <Input value={singleCustomerInfo.primaryEmail} />
          </li>
          <li>
            <b>Primary Phone:</b>
          </li>
          <li>
            <Input value={singleCustomerInfo.primaryPhone} />
          </li>
          <li>
            <b>HQ Address:</b>
          </li>
          <li>
            <Input
              style={{ width: '49.3%', marginRight: '5px' }}
              value={singleCustomerInfo.hqAddressLine1}
            />
            <Input
              style={{ width: '49.3%' }}
              value={singleCustomerInfo.hqAddressLine2}
            />
          </li>
          <li>
            <Input
              style={{ width: '32.5%', marginRight: '5px' }}
              value={singleCustomerInfo.hqCity}
            />
            <Select
              placeholder="State"
              style={{ width: '32.5%', marginRight: '5px' }}
              value={singleCustomerInfo.hqState}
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
            <Input
              style={{ width: '32.5%' }}
              value={singleCustomerInfo.hqZip}
            />
          </li>
          <li>
            <Input value={singleCustomerInfo.hqCountry} />
          </li>
          <li>
            <b>Active:</b>
          </li>
          <li>
            <li>
              <Radio.Group onChange={onChange} value={value}>
                <Radio value={1}>True</Radio>
                <Radio value={2}>False</Radio>
              </Radio.Group>
            </li>
          </li>
        </ul>
      </Col>
    </Row>
  );
};

const NCRClientInfo = () => {
  const [showInput, setShowInput] = useState<boolean>(false);
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const singleCustomerInfo = customer1;
  const location: samplePinDataObj[] = [
    {
      address: singleCustomerInfo.hqAddressLine1.concat(
        ' ',
        singleCustomerInfo.hqAddressLine2,
        ', ',
        singleCustomerInfo.hqCity,
        ', ',
        singleCustomerInfo.hqState,
        ' ',
        singleCustomerInfo.hqZip
      ),
      serial: 'NYC-12345678',
      coords: [40.70883762967066, -74.01100832100823],
    },
  ];

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  return (
    <Row gutter={20} className="h-full">
      <Col span={7}>
        <Card>
          {showInput ? <NCRClientInfoUpdateProps /> : <NCRClientInfoProps />}
          <Button type="primary" onClick={() => setShowInput(!showInput)}>
            {showInput ? 'Save' : 'Update Info'}
          </Button>
        </Card>
      </Col>
      <Col span={17}>
        <Card style={{ marginBottom: '20px' }}>
          <h1 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
            <b>Contact Info and Location</b>
          </h1>
          <AssetMap redData={location} height={400} />
        </Card>
        <Card>
          <ul>
            <li>
              <b>Contact Name:</b> {singleCustomerInfo.contactName}
            </li>
            <li>
              <b>Primary Email:</b> {singleCustomerInfo.primaryEmail}
            </li>
            <li>
              <b>Primary Phone:</b> {singleCustomerInfo.primaryPhone}
            </li>
            <li>
              <b>HQ Address:</b>
              {' '.concat(
                singleCustomerInfo.hqAddressLine1,
                ' ',
                singleCustomerInfo.hqAddressLine2
              )}
            </li>
            <li style={{ textIndent: '92px' }}>
              {singleCustomerInfo.hqCity.concat(
                ', ',
                singleCustomerInfo.hqState,
                ' ',
                singleCustomerInfo.hqZip
              )}
            </li>
            <li style={{ textIndent: '92px' }}>
              {singleCustomerInfo.hqCountry}
            </li>
          </ul>
        </Card>
      </Col>
    </Row>
  );
};

export default NCRClientInfo;
