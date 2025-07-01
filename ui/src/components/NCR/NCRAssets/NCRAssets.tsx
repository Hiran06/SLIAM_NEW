/* eslint-disable react/jsx-props-no-spreading */
/* eslint-disable react/jsx-boolean-value */
import React, { useState } from 'react';

import { useQueryClient } from '@tanstack/react-query';
import {
  Row,
  Col,
  Button,
  notification,
  Modal,
  TablePaginationConfig,
} from 'antd';
import { FilterValue } from 'antd/lib/table/interface';
// eslint-disable-next-line import/no-extraneous-dependencies
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';

import ClientSitesTable from '../../NCRClient/ClientSitesTable/ClientSitesTable';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';

import './NCRAssets.scss';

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

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
  };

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
