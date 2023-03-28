/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { ArrowLeftOutlined } from '@ant-design/icons';
import {
  Button,
  Card,
  Col,
  Row,
  Table,
  Modal,
  Form,
  Input,
  Radio,
  Select,
  Breadcrumb,
  Drawer,
  Tabs,
  TabsProps,
  notification,
  Empty,
} from 'antd';
import { LatLngTuple } from 'leaflet';
import { Link, useNavigate } from 'react-router-dom';

import { asset1MoveHistory } from './SampleAssetData/SampleAssets';
import ContractsService from '../../../APIServices/ContractsService';
import SitesService from '../../../APIServices/SiteService';
import states from '../../../assets/dataStates';
import { AssetType } from '../../../models/AssetType';
import { ServiceType } from '../../../models/ServiceType';
import { SiteType } from '../../../models/SiteType';
import * as ROUTES from '../../../Routes/Routes';
import AssetMap from '../../AssetMap/AssetMap';
import './ClientSingleSite.scss';
// eslint-disable-next-line import/order
import { samplePinDataObj } from '../../../models/PinDataType';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const ClientSingleSite = () => {
  const [current, setCurrent] = useState('mail');
  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [openRetireSiteModal, setOpenRetireSiteModal] = useState(false);
  const [openUpdateSiteModal, setOpenUpdateSiteModal] = useState(false);
  const [singleSite, setSingleSite] = useState<SiteType>();
  const siteID: string = window.location.pathname.split('/').pop()!;
  const customerID: string = window.location.pathname.split('/').slice(-3)[0];
  const moveHistory = asset1MoveHistory;
  const [successfulAlert, setSuccessfulAlert] = useState(false);
  const [errorAlert, setErrorAlert] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const contractID: string = window.location.pathname.split('/').pop()!;
  const [loadingServices, setLoadingServices] = useState(false);

  const navigate = useNavigate();

  const [deleteMessage, setDeleteMessage] = useState(
    ' Are you sure you want to Delete this contract? This action will remove the selected contract and all associated information from the ledger. If you wish to cancel any Contracts this action cannot be undone!'
  );

  const convertGeotagData = (geotagPoint: string | undefined) => {
    const geotagPoint2 = geotagPoint || '0, 0';
    const latLonArray = geotagPoint2.split(', ');
    const latLon: LatLngTuple = [
      Number(latLonArray[0]),
      Number(latLonArray[1]),
    ];
    return latLon;
  };
  const convertSiteDataToPin = (sites: any) => {
    const site: SiteType = sites!;
    const newSite: samplePinDataObj[] = [
      {
        address: ''.concat(
          site.addressLine1!,
          ', ',
          site.city!,
          ', ',
          site.state!,
          ' ',
          site.postalCode!,
          ', ',
          site.country!
        ),
        serial: site.ncrSiteId!,
        id: site.id!,
        locationStatus: 'curr',
        coords: convertGeotagData(site.geotag!),
      },
    ];
    setMapData(newSite);
    return newSite;
  };
  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

  const fetchSiteData = async () => {
    setLoadingServices(true);
    try {
      await ContractsService.getAllActiveContractServices(contractID!).then(
        (response) => {
          if (response.data.length >= 0) {
            setServiceData(response.data);
            setLoadingServices(false);
          } else {
            setLoadingServices(false);
          }
        }
      );
    } catch (error) {
      console.log(error);
    }
  };

  const onChange = (e: any) => {
    setCurrent(e.key);
  };
  const fetchSingleSite = async () => {
    try {
      const response = await SitesService.getSiteByID(siteID);
      setSingleSite(response.data);
      convertSiteDataToPin(response.data);
      fetchSiteData();
    } catch (error) {
      console.log(error);
    }
  };
  useEffect(() => {
    fetchSingleSite();
  }, []);

  const deleteSite = async () => {
    setLoadingDelete(true);
    try {
      const response = await SitesService.deleteSiteByID(siteID);
      setSuccessfulAlert(true);
      setTimeout(() => {
        navigate(`/ncr/customers/${customerID}/assets/`);
        setLoadingDelete(false);
      }, 3000);
      openNotificationWithIcon(
        'success',
        'Success',
        'Site deletion successful'
      );

      return response;
    } catch (error) {
      setLoadingDelete(false);
      openNotificationWithIcon('error', 'Failed', 'Site deletion failed');
      setErrorAlert(true);
      console.log(error);
    }
  };

  const updateSite = async () => {
    try {
      const response = await SitesService.updateSite(siteID, singleSite!);
      setSingleSite(response.data);
      setSuccessfulAlert(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Site update successfully'
      );
      setLoading(false);
      setOpenUpdateSiteModal(false);
      return response;
    } catch (error) {
      setErrorAlert(true);
      openNotificationWithIcon('error', 'Failed', 'Site update failed');
      setLoading(false);
    }
  };

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  const convertDate = (date: any) => {
    const datetime = new Date(date);
    return datetime.toLocaleDateString();
  };

  return (
    <Row gutter={20} className="h-full">
      {contextHolder}
      <Col span={24}>
        <Breadcrumb style={{ margin: '16px 0' }}>
          <Breadcrumb.Item>
            <Link to={ROUTES.DASHBOARD_NCR}>Home</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>
            <Link
              to={`${ROUTES.DASHBOARD_NCR}/${ROUTES.CLIENT_PROFILE}/${ROUTES.CLIENT_PROFILE_ASSETS}`}
            >
              Sites
            </Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>Site: {singleSite?.id}</Breadcrumb.Item>
        </Breadcrumb>
      </Col>
      <Col span={24}>
        <div className="asset-cta-toolbar">
          <div className="asset-action-buttons">
            <Button
              className="updateSiteButton"
              type="primary"
              size="large"
              onClick={() => setOpenUpdateSiteModal(true)}
            >
              Update Site
            </Button>
            <Button
              className="updateSiteButton"
              type="primary"
              size="large"
              onClick={() => setOpenRetireSiteModal(true)}
            >
              Retire Site
            </Button>
          </div>
        </div>
      </Col>
      <Col span={8}>
        <Card title="Site Information">
          <ul className="SitePropsList">
            <li>
              <p>
                <span>ID: </span>
                {singleSite?.ncrSiteId}
              </p>
            </li>
            <li>
              <p>
                <span>Customer ID: </span>
                {singleSite?.customerId}
              </p>
            </li>
            <li>
              <p>
                <span>Name: </span>
                {singleSite?.name}
              </p>
            </li>
            <li>
              <p>
                <span>Branch No: </span>
                {singleSite?.branchNo}
              </p>
            </li>
            {/* <li>
              <p>
                <span>Site Pulse: </span>
                {singleSite?.sitePulse}
              </p>
            </li> */}
            <li>
              <p>
                <span>Site Duns: </span>
                {singleSite?.siteDuns}
              </p>
            </li>
            <li>
              <p>
                <span>Original Corp: </span>
                {singleSite?.originalCorp}
              </p>
            </li>
            <li>
              <p>
                <span>Address: </span>
                {singleSite?.addressLine1},{singleSite?.city},{' '}
                {singleSite?.state},{singleSite?.postalCode},{' '}
                {singleSite?.country}
              </p>
            </li>
            <li>
              <p>
                <span>Site Usage: </span>
                {singleSite?.siteUsage}
              </p>
            </li>
            <li>
              <p>
                <span>Channel Org Code: </span>
                {singleSite?.channelOrgCode}
              </p>
            </li>
            <li>
              <p>
                <span>Site Preferred Language: </span>
                {singleSite?.sitePrefLang}
              </p>
            </li>
            <li>
              <p>
                {' '}
                <span>Status: </span>
                {singleSite?.siteStatus}
              </p>
            </li>
            <li>
              <p>
                <span>Created: </span>
                {convertDate(singleSite?.createdAt)}
              </p>
            </li>
            <li>
              <p>
                <span>Last Updated: </span>
                {convertDate(singleSite?.updatedAt)}
              </p>
            </li>
          </ul>
        </Card>
      </Col>
      <Col span={16}>
        <Card title="Current Site Location">
          {mapData?.length > 0 ? (
            <AssetMap siteData={mapData!} height={576} />
          ) : (
            <Empty
              image={Empty.PRESENTED_IMAGE_SIMPLE}
              description="No assets found"
            />
          )}
        </Card>
      </Col>
      <Drawer
        title="Update Site"
        open={openUpdateSiteModal}
        placement="right"
        size="large"
        closable
        onClose={() => setOpenUpdateSiteModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenUpdateSiteModal(false)}
          >
            Cancel
          </Button>,
          <Button
            style={{ marginLeft: '10px' }}
            key="submit"
            type="primary"
            size="large"
            onClick={() => updateSite()}
          >
            Update Site
          </Button>,
        ]}
      >
        <Form>
          <Form.Item label="Name">
            <Input
              placeholder="Enter Name"
              value={singleSite?.name}
              onChange={(e) => {
                setSingleSite({
                  ...singleSite!,
                  name: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Branch Number">
            <Input
              disabled
              placeholder="Enter Branch Number"
              value={singleSite?.branchNo}
              onChange={(e) => {
                setSingleSite({
                  ...singleSite!,
                  branchNo: e.target.value,
                });
              }}
            />
          </Form.Item>

          <Form.Item label="Site Status">
            <Input
              placeholder="Enter Site Status"
              value={singleSite?.siteStatus}
              onChange={(e) => {
                setSingleSite({
                  ...singleSite!,
                  siteStatus: e.target.value,
                });
              }}
            />
          </Form.Item>

          <Form.Item label="Site Pulse">
            <Radio.Group
              value={singleSite?.sitePulse}
              onChange={(e) =>
                setSingleSite({ ...singleSite!, sitePulse: e.target.value })
              }
            >
              <Radio value="true">Yes</Radio>
              <Radio value="false">No</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item label="Geo Tag">
            <Input
              placeholder="Enter Geo Tag Latitude"
              disabled
              value={singleSite?.geotag}
              onChange={(e) => {
                setSingleSite({ ...singleSite!, geotag: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Expected Address">
            <Input
              placeholder="Address 1"
              value={singleSite?.addressLine1}
              onChange={(e) =>
                setSingleSite({
                  ...singleSite!,
                  addressLine1: e.target.value,
                })
              }
            />
            <Input
              placeholder="City"
              value={singleSite?.city}
              onChange={(e) =>
                setSingleSite({
                  ...singleSite!,
                  city: e.target.value,
                })
              }
            />
            <Select
              placeholder="State"
              value={singleSite?.state}
              onChange={(e) =>
                setSingleSite({
                  ...singleSite!,
                  state: e,
                })
              }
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
              placeholder="Zip Code"
              value={singleSite?.postalCode}
              onChange={(e) =>
                setSingleSite({
                  ...singleSite!,
                  postalCode: e.target.value,
                })
              }
            />
            <Input
              placeholder="Province"
              value={singleSite?.province}
              onChange={(e) =>
                setSingleSite({
                  ...singleSite!,
                  province: e.target.value,
                })
              }
            />
            <Input
              placeholder="Country"
              value={singleSite?.country}
              onChange={(e) =>
                setSingleSite({
                  ...singleSite!,
                  country: e.target.value,
                })
              }
            />
          </Form.Item>
          <Form.Item label="Service Location Code">
            <Input
              placeholder="Enter Contract Number"
              value={singleSite?.serviceLocationCode}
              onChange={(e) => {
                setSingleSite({
                  ...singleSite!,
                  serviceLocationCode: e.target.value,
                });
              }}
            />
          </Form.Item>

          {/* <Form.Item label="Expected Address">
            <Input placeholder="Address 1" />
            <Input placeholder="Address 2" />
            <Input placeholder="City" />
            <Select placeholder="State">
              <Select.Option value="1">State</Select.Option>
              <Select.Option value="2">Option 2</Select.Option>
              <Select.Option value="3">Option 3</Select.Option>
            </Select>
            <Input placeholder="Zip" />
          </Form.Item> */}
          {/* <Form.Item label="Currently at destination?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
            </Radio.Group>
          </Form.Item> */}
        </Form>
      </Drawer>
      <Modal
        title="Retire Site"
        open={openRetireSiteModal}
        onCancel={() => setOpenRetireSiteModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenRetireSiteModal(false)}
          >
            Cancel
          </Button>,
          <Button
            key="submit"
            type="primary"
            size="large"
            danger
            loading={loadingDelete}
            onClick={() => deleteSite()}
          >
            Retire Site
          </Button>,
        ]}
      >
        Are you sure you want to Remove this Site? This action will remove the
        selected Site and all associated information from the ledger. If you
        wish to Retire any Sites, select Update Site and set Retired to True.
        This action cannot be undone!
      </Modal>{' '}
      {/* <Modal
        title="Update Location"
        open={openUpdateSiteLocationModal}
        onCancel={() => setOpenUpdateSiteLocationModal(false)}
      >
        <Form>
          <Form.Item label="Location">
            <Input placeholder="Enter Location" />
          </Form.Item>
          <Form.Item label="Geo Location Co-ordinates">
            <Input placeholder="Enter Geo Co-Ordinates" />
          </Form.Item>
          <Form.Item label="Address">
            <Input placeholder="Address 1" />
            <Input placeholder="Address 2" />
            <Input placeholder="City" />
            <Select placeholder="State">
              <Select.Option value="1">State</Select.Option>
              <Select.Option value="2">Option 2</Select.Option>
              <Select.Option value="3">Option 3</Select.Option>
            </Select>
            <Input placeholder="Zip" />
          </Form.Item>
        </Form>
      </Modal> */}
    </Row>
  );
};

export default ClientSingleSite;
