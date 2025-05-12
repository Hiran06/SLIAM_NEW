/* eslint-disable react/jsx-props-no-spreading */
/* eslint-disable react/jsx-boolean-value */
import React, { useState } from 'react';

import {
  Row,
  Col,
  Button,
  Drawer,
  Select,
  Form,
  Input,
  notification,
  Modal,
  TablePaginationConfig,
} from 'antd';
import { FilterValue } from 'antd/lib/table/interface';
// eslint-disable-next-line import/no-extraneous-dependencies
import { useForm, Controller } from 'react-hook-form';
import { useMutation, useQuery, useQueryClient } from 'react-query';
import { useNavigate } from 'react-router-dom';

import AssetService from '../../../APIServices/AssetService';
import CustomerService from '../../../APIServices/CustomerService';
import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { AssetType } from '../../../models/AssetType';
import ClientSitesTable from '../../NCRClient/ClientSitesTable/ClientSitesTable';
import SiteSelector from '../../SiteSelector/SiteSelector';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';

import './NCRAssets.scss';

type NotificationType = 'success' | 'info' | 'warning' | 'error';
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}
const NCRAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [createLoading, setCreateLoading] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [openSearchModal, setOpenSearchModal] = useState(false);
  const navigate = useNavigate();
  const [selectedSite, setSelectedSite] = useState<any>();
  const queryClient = useQueryClient();
  const {
    setValue,
    handleSubmit,
    control,
    getValues,
    reset,
    formState: { errors, isSubmitSuccessful, isValid },
  } = useForm({
    defaultValues: {
      assetType: 'ATM',
      serialNbr: '',
      itemInstance: '',
      productId: '',
      softwareKeyId: '',
      scanLatitude: '',
      scanLongitude: '',
      retired: null,
      active: null,
      customer: {
        id: null,
      },
      site: {
        id: '',
      },
    },
  });

  const emptyFieldsOnCancel = () => {
    reset();
    setAddNewAssetOpen(!addNewAssetOpen);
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

  const onCreateAsset = async (assetData: AssetType) => {
    const { data: response } = await AssetService.createAsset(assetData);
    return response;
  };

  const mutation = useMutation(onCreateAsset, {
    onSuccess: () => {
      openNotificationWithIcon(
        'success',
        'Asset Created Successfully',
        'Asset has been created successfully'
      );
      setAddNewAssetOpen(false);
      queryClient.invalidateQueries('assets');
    },
    onError: (error: any) => {
      openNotificationWithIcon(
        'error',
        `${error?.response.data.message}`,
        'Asset creation failed'
      );
    },
  });

  const onSubmit = (data: any) => {
    mutation.mutate(data);
    reset();
  };

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
  };

  const { data: customers, isLoading } = useQuery(['customers'], () =>
    CustomerService.getCustomers(0, 20)
  );

  const selectSiteForForm = (id: string) => {
    setSelectedSite(id);
    setOpenSearchModal(false);
    setValue('site.id', id, { shouldValidate: true });
  };

  return (
    <Row gutter={16}>
      {contextHolder}

      <Col span={24}>
        <NCRAssetTable
          tableAction={getSingleAssetView}
          tableTitle="Assets"
          isCustomer={false}
        />
      </Col>

      <Modal
        title="Select Site"
        open={openSearchModal}
        destroyOnHidden
        onCancel={() => setOpenSearchModal(false)}
        width="80%"
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenSearchModal(false)}
          >
            Close
          </Button>,
        ]}
      >
        <ClientSitesTable
          tableAction={selectSiteForForm}
          customerId={getValues('customer.id')!}
          siteSelector
          isCustomer
        />
      </Modal>
    </Row>
  );
};

export default NCRAssets;
