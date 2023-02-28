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
import { sampleBreakFixData } from '../../AssetMap/SampleData';

const NCRClientInfo = () => {
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const singleCustomerInfo = customer1;
  const locations = customer1Locations;

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  const navigate = useNavigate();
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
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={7}>
            <Card id="ContractProps">
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Client Information</b>
              </h1>
              <ul className="AssetPropsList">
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
                <li style={{ textIndent: '126px' }}>
                  {singleCustomerInfo.hqCity.concat(
                    ', ',
                    singleCustomerInfo.hqState,
                    ' ',
                    singleCustomerInfo.hqZip
                  )}
                </li>
                <li style={{ textIndent: '126px' }}>
                  {singleCustomerInfo.hqCountry}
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
              <Button
                className="updateInfoButton"
                type="primary"
                onClick={() => toggleUpdate(true)}
              >
                Update Info
              </Button>
            </Card>
            <Card className="updateProps" id="UpdateProps">
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Update Information</b>
              </h1>
              <ul className="UpdatePropsList">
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
                  <b>Created:</b>
                </li>
                <li>
                  <Input value={singleCustomerInfo.createdAt} />
                </li>
                <li>
                  <b>Updated:</b>
                </li>
                <li>
                  <Input value={singleCustomerInfo.updatedAt} />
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
              <Button
                className="saveButton"
                type="primary"
                onClick={() => toggleUpdate(false)}
              >
                Save
              </Button>
            </Card>
          </Col>
          <Col span={17}>
            <Card>
              <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                <b>Locations</b>
              </h1>
              <AssetMap redData={locations} />
            </Card>
            <Card>
              <SitesTable />
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default NCRClientInfo;
