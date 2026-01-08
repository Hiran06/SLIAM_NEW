/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-underscore-dangle */
import React, { useEffect, useState } from 'react';

import {
  CloseCircleOutlined,
  DeleteFilled,
  EditFilled,
  ExclamationCircleFilled,
} from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Card,
  Col,
  Empty,
  Form,
  Input,
  Popconfirm,
  Row,
  Space,
  Table,
  AutoComplete,
  Modal,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { AxiosError } from 'axios';
import { useBlocker } from 'react-router-dom';

import AuditTrailModal from './AuditTrailModal';
import { customerMapValidation } from './customerMapValidations';
import DataFilters from './DataFilters';
import TableActions from './TableActions';
import TableCustomerMapColFilters from './TableCustomerMapColFilters';
import CustomerMapService from '../../APIServices/CustomerMapService';
import { useUserPreferences } from '../../Context/UserPreferencesProvider';
import useAuth from '../../hooks/useAuth';
import { useMultipleFilters } from '../../hooks/useMultipleFilters';
import { type CustomerMapType } from '../../models/CustomerMap';
import { isEmpty, setValidationErrors } from '../../utils/helpers';
import TableCustomSorter from '../comman/TableCustomSorter';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

type CustomerMapTableProps = {
  openNotificationWithIcon: (
    type: NotificationType,
    title: string,
    description: React.ReactNode
  ) => void;
};

const CustomerMapTable = ({
  openNotificationWithIcon,
}: CustomerMapTableProps) => {
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const userDetails = useAuth();

  const queryClient = useQueryClient();
  const updateMutation = useMutation({
    mutationKey: ['customer-map-update'],
    mutationFn: CustomerMapService.update,
  });
  const deleteMutation = useMutation({
    mutationKey: ['customer-map-delete'],
    mutationFn: CustomerMapService.delete,
  });
  const addMutation = useMutation({
    mutationKey: ['customer-map-add'],
    mutationFn: CustomerMapService.add,
  });
  const syncMutation = useMutation({
    mutationKey: ['customer-map-sync'],
    mutationFn: () => CustomerMapService.postAutomationRule(),
  });
  const [auditTrail, setAuditTrail] = useState(false);
  const [auditRecord, setAuditRecord] = useState<CustomerMapType>(null!);
  const [isDeleted, setIsDeleted] = useState('false');
  const [newRecord, setNewRecord] = useState<CustomerMapType>(
    {} as CustomerMapType
  );
  const [entryCount, setEntryCount] = useState(0);
  const [customerMapData, setCustomerMapData] = useState<CustomerMapType[]>(
    [] as CustomerMapType[]
  );
  const [page, setPage] = React.useState(0);
  const [pageSize, setPageSize] = React.useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  // const [filters, setFilters] = useState('');
  const [validationsErr, setValidationErr] = useState<{
    [key: string]: string;
  }>();
  const [serviceNbr, setServiceNbr] = useState<string | undefined>();
  const [sortBy, setSortBy] = useState<string>('customerNbr');
  const [sortOrder, setSortOrder] = useState<string>('desc');

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  // prevent navagation when there are unsaved changes
  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) =>
      entryCount > 0 && currentLocation.pathname !== nextLocation.pathname
  );
  const [modal, contextHolder] = Modal.useModal();

  const handleValidation = (formObjectValues: CustomerMapType) => {
    const invalidFields = setValidationErrors(
      customerMapValidation,
      formObjectValues
    );
    setValidationErr(invalidFields);
    if (isEmpty(invalidFields)) {
      return true;
    }
    return false;
  };

  const handleValidationUpdate = (key: string) => {
    setValidationErr((prevData) => {
      const newData = { ...prevData };
      delete newData[key];
      return newData;
    });
  };

  // fetch data
  const {
    data: customerMap,
    isLoading,
    refetch,
  } = useQuery({
    queryKey: [
      'customer-map',
      page,
      pageSize,
      isDeleted,
      multipleFilters,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      CustomerMapService.getCustomerMap(
        page,
        pageSize,
        isDeleted,
        multipleFilters,
        sortBy,
        sortOrder
      ),
  });

  const {
    data: customerMapLookup,
    isFetching: customerMapLookupFetching,
    refetch: customerMapLookupRefetch,
  } = useQuery({
    queryKey: ['customer-map-lookup'],
    queryFn: () => CustomerMapService.getCustomerMapLookup(),
    staleTime: 0,
  });

  const {
    data: serviceRowLookup,
    isFetching: serviceRowLookupFetching,
    // refetch: serviceRowLookupRefetch,
  } = useQuery({
    queryKey: ['service-row-lookup', serviceNbr],
    queryFn: () => CustomerMapService.getServiceMapByServiceNbr(serviceNbr),
    enabled: !!serviceNbr,
  });

  useEffect(() => {
    if (customerMap?.data) {
      setCustomerMapData(customerMap.data);
    }
  }, [customerMap]);

  useEffect(() => {
    if (serviceRowLookup?.data) {
      setNewRecord({
        ...newRecord,
        serviceId: {
          ...newRecord.serviceId,
          serviceType: serviceRowLookup.data.serviceType,
          serviceDescription: serviceRowLookup.data.serviceDescription,
        },
      });
    }
  }, [serviceNbr, serviceRowLookup]);

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

  const handleValueChange = async (value: string, key: string) => {
    const trimedValue = value.trim();
    if (key !== 'serviceNbr') {
      setNewRecord({
        ...newRecord,
        [key]: trimedValue, // Store all values as strings for proper validation
      });
    }
    if (key === 'serviceNbr') {
      setNewRecord({
        ...newRecord,
        serviceId: {
          serviceNbr: trimedValue,
          serviceType: '',
          serviceDescription: '',
        },
      });
      setServiceNbr(trimedValue);
    }
    handleValidationUpdate(key);
  };

  const handleChange = (pagination: any) => {
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  const clearFilters = () => {
    queryClient.invalidateQueries({ queryKey: ['customer-map'] });
    tableRefresh();
    setMultipleFilters(null);
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
    refetch();
  };

  const handleNewRow = () => {
    customerMapLookupRefetch();
    setValidationErr({});
    const newEntry = {
      id: '',
      assetClass: '',
      productId: '',
      serviceId: {
        serviceNbr: '',
        serviceType: '',
        serviceDescription: '',
      },
      annualRate: '',
      coverage: '',
      customerNbr: '',
      quoteNbr: '',
    };

    setNewRecord(newEntry);
    setCustomerMapData([newEntry, ...customerMapData]);
  };

  const handleSave = () => {
    const role = userDetails?.auth?.roles[0] || 'ncr-admin';
    if (!handleValidation(newRecord)) {
      return;
    }
    addMutation.mutate(
      { ...newRecord, createdBy: role, updatedBy: role },
      {
        onSuccess: () => {
          setNewRecord({} as CustomerMapType);
          clearFilters();
          setEntryCount(entryCount + 1);
          openNotificationWithIcon(
            'success',
            'Success',
            'Customer map entry successfully added'
          );
        },
        onError: (error) => {
          const axiosError = error as AxiosError;
          openNotificationWithIcon(
            'error',
            'Error',
            `Failed to update customer map entry: ${
              typeof axiosError.response?.data === 'object' &&
              axiosError.response?.data &&
              'message' in axiosError.response.data
                ? (axiosError.response.data as { message?: string }).message
                : JSON.stringify(
                    axiosError.response?.data ?? axiosError.message
                  )
            }`
          );
        },
      }
    );
  };

  const handleUpdate = (id: string) => {
    const role = userDetails?.auth?.roles[0] || 'ncr-admin';
    const customerMapRow = customerMapData.find((row) => row.id === id);
    if (
      Number(customerMapRow?.annualRate) === Number(newRecord.annualRate) &&
      String(customerMapRow?.coverage).trim() ===
        String(newRecord.coverage).trim() &&
      String(customerMapRow?.quoteNbr).trim() ===
        String(newRecord.quoteNbr).trim()
    ) {
      openNotificationWithIcon('info', 'Info', 'No changes detected to update');
      return;
    }
    if (!handleValidation(newRecord)) {
      return;
    }
    updateMutation.mutate(
      { ...newRecord, createdBy: role, updatedBy: role },
      {
        onSuccess: () => {
          setNewRecord({} as CustomerMapType);
          clearFilters();
          setEntryCount(entryCount + 1);
          openNotificationWithIcon(
            'success',
            'Success',
            'Customer map entry successfully updated'
          );
        },
        onError: (error) => {
          const axiosError = error as AxiosError;
          openNotificationWithIcon(
            'error',
            'Error',
            `Failed to update customer map entry: ${
              typeof axiosError.response?.data === 'object' &&
              axiosError.response?.data &&
              'message' in axiosError.response.data
                ? (axiosError.response.data as { message?: string }).message
                : JSON.stringify(
                    axiosError.response?.data ?? axiosError.message
                  )
            }`
          );
        },
      }
    );
  };

  const handleCancel = () => {
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
    const customerMapRow = customerMapData.filter((row) => row.id !== '');
    setCustomerMapData(customerMapRow);
    setServiceNbr(undefined);
  };

  const handleDelete = (record: CustomerMapType) => {
    deleteMutation.mutate(record, {
      onSuccess: () => {
        queryClient.invalidateQueries({ queryKey: ['customer-map'] });
        tableRefresh();
        setEntryCount(entryCount + 1);
        openNotificationWithIcon(
          'success',
          'Success',
          'Customer map entry successfully deleted'
        );
      },
      onError: (error) => {
        const axiosError = error as AxiosError;
        return openNotificationWithIcon(
          'error',
          'Error',
          `Failed to delete customer map entry: ${axiosError.message}`
        );
      },
    });
  };

  const handleSyncConfirm = () => {
    syncMutation.mutate(undefined, {
      onSuccess: () => {
        refetch();
        setEntryCount(0);
        // to update values in asset Service Contracts service mapping modal
        queryClient.invalidateQueries({
          queryKey: ['recentUploads', 'serviceMapping', 'singleAsset'],
        });
        openNotificationWithIcon(
          'success',
          'Success',
          <span>
            Customer map data successfully synced. Please visit{' '}
            <b>Data Management</b> page to see the progress of sync
          </span>
        );
      },
      onError: (error) => {
        const axiosError = error as AxiosError;
        openNotificationWithIcon(
          'error',
          'Error',
          `Failed to sync customer map entry: ${
            typeof axiosError.response?.data === 'object' &&
            axiosError.response?.data &&
            'message' in axiosError.response.data
              ? (axiosError.response.data as { message?: string }).message
              : JSON.stringify(axiosError.response?.data ?? axiosError.message)
          }`
        );
      },
    });
    if (blocker.state === 'blocked') {
      blocker.reset();
    }
  };

  const handleAuditLog = (id: string) => {
    const customerMapRow = customerMap?.data.find(
      (row: CustomerMapType) => row.id === id
    );
    setAuditRecord(customerMapRow);
    setAuditTrail(true);
  };

  useEffect(() => {
    tableRefresh();
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
  }, [multipleFilters]);

  const handleSort = (column: string) => {
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
    if (sortBy === column && sortOrder === '') {
      setSortOrder('desc');
      return;
    }
    if (sortBy === column && sortOrder === 'desc') {
      setSortOrder('asc');
      return;
    }
    if (sortBy === column && sortOrder === 'asc') {
      setSortBy('customerNbr');
      setSortOrder('desc');
      return;
    }
    if (sortBy !== column) {
      setSortBy(column);
      setSortOrder('desc');
      return;
    }
    if (multipleFilters === null) {
      tableRefresh();
    }
  };

  const showConfirm = () => {
    modal.confirm({
      title: 'Unsync changed detected',
      icon: <ExclamationCircleFilled />,
      content: (
        <p>
          You have unsynced changes. <br />
          Please click <b>Sync</b> before navigating to different page?
        </p>
      ),
      okCancel: true,
      okText: `Sync${entryCount > 0 ? ` (${entryCount})` : ''}`,
      onOk: () => handleSyncConfirm(),
      onCancel: () => {
        if (blocker.state === 'blocked') {
          blocker.reset();
          blocker.state = 'blocked';
        }
      },
    });
  };

  useEffect(() => {
    if (blocker.state === 'blocked' && entryCount > 0) {
      showConfirm();
    }
  }, [blocker.state, entryCount]);

  // columns for the table
  const columns: ColumnsType<CustomerMapType> = [
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('assetClass')}
        >
          <TableCustomSorter
            title="Class (First 4 digit of Prod ID)"
            sortOrder={sortOrder}
            column="assetClass"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'assetClass',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'assetClass',
          'Class (First 4 digit of Prod ID)',
          setMultipleFilters,
          multipleFilters
        ),
      width: '10%',
      render: (record: CustomerMapType) =>
        !record.assetClass ? (
          <Form.Item style={{ margin: '-5px', width: 150 }}>
            <Input
              status={validationsErr?.assetClass ? 'error' : ''}
              placeholder="Enter Class"
              defaultValue={newRecord.assetClass}
              onChange={(e) => handleValueChange(e.target.value, 'assetClass')}
              autoFocus
            />
            {validationsErr?.assetClass && (
              <span className="text-red-500 text-xs">
                {validationsErr.assetClass}
              </span>
            )}
          </Form.Item>
        ) : (
          <div>{record.assetClass}</div>
        ),
      // ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('productId')}>
          <TableCustomSorter
            title="Product ID"
            sortOrder={sortOrder}
            column="productId"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'productId',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'productId',
          'Product ID',
          setMultipleFilters,
          multipleFilters
        ),
      render: (record: CustomerMapType) =>
        !record.assetClass && !record.productId ? (
          <Form.Item style={{ margin: '-5px', width: 175 }}>
            {!customerMapLookupFetching ? (
              <AutoComplete
                options={Array.from(
                  customerMapLookup?.data?.productIds || [],
                  (x) => ({ label: x, value: x })
                )}
                filterOption
                notFoundContent="No suggestions available"
                placeholder="Enter Product ID"
                defaultValue={newRecord.productId}
                getPopupContainer={(trigger) => trigger.parentElement}
                onChange={(value) => handleValueChange(value, 'productId')}
              />
            ) : (
              <span className="text-xs text-gray-400">
                Fetching values for autocomplete...
              </span>
            )}
            {validationsErr?.productId && (
              <span className="text-red-500 text-xs">
                {validationsErr.productId}
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="whitespace-nowrap">{record.productId}</div>
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('serviceId.serviceNbr')}
        >
          <TableCustomSorter
            title="Service ID"
            sortOrder={sortOrder}
            column="serviceId.serviceNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'serviceId',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'serviceId',
          'Service ID',
          setMultipleFilters,
          multipleFilters
        ),
      render: (record: CustomerMapType) =>
        !record.serviceId?.serviceNbr ? (
          <Form.Item style={{ margin: '-5px', width: 175 }}>
            {!customerMapLookupFetching ? (
              <AutoComplete
                filterOption
                notFoundContent="No suggestions available"
                options={Array.from(
                  customerMapLookup?.data?.serviceNbrs || [],
                  (x) => ({ label: x, value: x })
                )}
                placeholder="Enter Service ID"
                defaultValue={newRecord?.serviceId?.serviceNbr}
                getPopupContainer={(trigger) => trigger.parentElement}
                onChange={(value) => handleValueChange(value, 'serviceNbr')}
              />
            ) : (
              <span className="text-xs text-gray-400">
                Fetching values for autocomplete...
              </span>
            )}
            {validationsErr?.['serviceId.serviceNbr'] && (
              <span className="text-red-500 text-xs">
                {validationsErr['serviceId.serviceNbr']}
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="whitespace-nowrap">{record.serviceId.serviceNbr}</div>
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('serviceId.serviceDescription')}
        >
          <TableCustomSorter
            title="Service Description"
            sortOrder={sortOrder}
            column="serviceId.serviceDescription"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'serviceDescription',
      render: (record: CustomerMapType) =>
        !record.serviceId.serviceDescription ? (
          <Form.Item style={{ margin: '-5px', width: 200 }}>
            {!serviceRowLookupFetching ? (
              <Input
                placeholder="Autofill based on Service ID"
                value={newRecord?.serviceId?.serviceDescription}
                readOnly
              />
            ) : (
              <span className="text-xs text-gray-400">
                Fetching values to autofill...
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="w-64 whitespace-break-spaces">
            {record.serviceId.serviceDescription}
          </div>
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('annualRate')}
        >
          <TableCustomSorter
            title="Annual Rate"
            sortOrder={sortOrder}
            column="annualRate"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'annualRate',
      render: (record: CustomerMapType) =>
        !record.annualRate || newRecord?.id === record.id ? (
          <Form.Item style={{ margin: '-5px', width: 160 }}>
            <Input
              type="text"
              pattern="^(0|[1-9]\d*)(\.\d+)?$"
              status={validationsErr?.annualRate ? 'error' : ''}
              placeholder="Enter Annual Rate"
              defaultValue={newRecord?.annualRate}
              onChange={(e) => handleValueChange(e.target.value, 'annualRate')}
              autoFocus={!!record.annualRate}
            />
            {validationsErr?.annualRate && (
              <span className="text-red-500 text-xs">
                {validationsErr.annualRate}
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="text-right">{record.annualRate}</div>
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('coverage')}>
          <TableCustomSorter
            title="Coverage"
            sortOrder={sortOrder}
            column="coverage"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'coverage',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'coverage',
          'Coverage',
          setMultipleFilters,
          multipleFilters
        ),
      render: (record: CustomerMapType) =>
        !record.coverage || newRecord?.id === record.id ? (
          <Form.Item style={{ margin: '-5px', width: 160 }}>
            {!customerMapLookupFetching ? (
              <AutoComplete
                status={validationsErr?.coverage ? 'error' : ''}
                filterOption
                options={Array.from(
                  customerMapLookup?.data?.coverageCodes || [],
                  (x) => ({ label: x, value: x })
                )}
                placeholder="Enter Coverage"
                notFoundContent="No suggestions available"
                getPopupContainer={(trigger) => trigger.parentElement}
                onChange={(value) => handleValueChange(value, 'coverage')}
                defaultValue={newRecord.coverage}
              />
            ) : (
              <span className="text-xs text-gray-400">
                Fetching values for autocomplete...
              </span>
            )}
            {validationsErr?.coverage && (
              <span className="text-red-500 text-xs">
                {validationsErr.coverage}
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="text-right">{record.coverage}</div>
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('customerNbr')}
        >
          <TableCustomSorter
            title="Customer Nbr"
            sortOrder={sortOrder}
            column="customerNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'customerNbr',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'customerNbr',
          'Customer Number',
          setMultipleFilters,
          multipleFilters
        ),
      render: (record: CustomerMapType) =>
        !record.customerNbr ? (
          <Form.Item
            style={{
              margin: '-5px',
              width: 160,
            }}
          >
            <Input
              status={validationsErr?.customerNbr ? 'error' : ''}
              placeholder="Enter Customer Number"
              defaultValue={newRecord.customerNbr}
              onChange={(e) => handleValueChange(e.target.value, 'customerNbr')}
            />
            {validationsErr?.customerNbr && (
              <span className="text-red-500 text-xs">
                {validationsErr.customerNbr}
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="text-right">{record.customerNbr}</div>
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('quoteNbr')}>
          <TableCustomSorter
            title="Quote Nbr"
            sortOrder={sortOrder}
            column="quoteNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'quoteNbr',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'quoteNbr',
          'Quote Number',
          setMultipleFilters,
          multipleFilters
        ),
      render: (record: CustomerMapType) =>
        !record.quoteNbr || (newRecord && newRecord.id === record.id) ? (
          <Form.Item style={{ margin: '-5px', width: 150 }}>
            <Input
              status={validationsErr?.quoteNbr ? 'error' : ''}
              placeholder="Enter Quote Number"
              defaultValue={newRecord.quoteNbr || ''}
              onChange={(e) => handleValueChange(e.target.value, 'quoteNbr')}
            />
            {validationsErr?.quoteNbr && (
              <span className="text-red-500 text-xs">
                {validationsErr.quoteNbr}
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="text-right whitespace-nowrap">{record.quoteNbr}</div>
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('serviceId.serviceType')}
        >
          <TableCustomSorter
            title="Service Type"
            sortOrder={sortOrder}
            column="serviceId.serviceType"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'serviceType',
      filterDropdown: (props) =>
        TableCustomerMapColFilters(
          props,
          'serviceType',
          'Service Type',
          setMultipleFilters,
          multipleFilters
        ),
      render: (record: CustomerMapType) =>
        !record.serviceId.serviceType ? (
          <Form.Item style={{ margin: '-5px', width: 150 }}>
            {!serviceRowLookupFetching ? (
              <Input
                placeholder="Autofill based on Service ID"
                value={newRecord?.serviceId?.serviceType}
                readOnly
              />
            ) : (
              <span className="text-xs text-gray-400">
                Fetching values to autofill...
              </span>
            )}
          </Form.Item>
        ) : (
          <div className="text-right">{record.serviceId.serviceType}</div>
        ),
    },
    {
      title: 'Actions',
      key: 'actions',
      render: (record: CustomerMapType) => {
        return !record.id || newRecord?.id === record.id ? (
          <Space size="middle" align="center">
            <Button
              type="primary"
              size="small"
              onClick={
                newRecord?.id ? () => handleUpdate(newRecord.id!) : handleSave
              }
            >
              {newRecord?.id ? 'Update' : 'Save'}
            </Button>
            <Button type="text" size="small" onClick={handleCancel}>
              Cancel
            </Button>
          </Space>
        ) : (
          <Space size="middle" align="center">
            <Button
              type="text"
              size="small"
              onClick={() => handleAuditLog(record.id!)}
            >
              <svg
                xmlns="http://www.w3.org/2000/svg"
                viewBox="0 0 24 24"
                fill="currentColor"
                className="h-5 w-5"
              >
                <path d="M11.644 1.59a.75.75 0 0 1 .712 0l9.75 5.25a.75.75 0 0 1 0 1.32l-9.75 5.25a.75.75 0 0 1-.712 0l-9.75-5.25a.75.75 0 0 1 0-1.32l9.75-5.25Z" />
                <path d="m3.265 10.602 7.668 4.129a2.25 2.25 0 0 0 2.134 0l7.668-4.13 1.37.739a.75.75 0 0 1 0 1.32l-9.75 5.25a.75.75 0 0 1-.71 0l-9.75-5.25a.75.75 0 0 1 0-1.32l1.37-.738Z" />
                <path d="m10.933 19.231-7.668-4.13-1.37.739a.75.75 0 0 0 0 1.32l9.75 5.25c.221.12.489.12.71 0l9.75-5.25a.75.75 0 0 0 0-1.32l-1.37-.738-7.668 4.13a2.25 2.25 0 0 1-2.134-.001Z" />
              </svg>
            </Button>
            {!record.isdeleted && (
              <>
                <Button
                  type="text"
                  size="small"
                  disabled={!isEmpty(newRecord)}
                  onClick={() => {
                    customerMapLookupRefetch();
                    setValidationErr({});
                    setNewRecord({
                      ...record,
                      // No need for explicit conversion since annualRate can be number or string
                    });
                  }}
                >
                  <EditFilled />
                </Button>
                <div>
                  <Popconfirm
                    placement="topRight"
                    title="Are you sure to delete this entry?"
                    onConfirm={() => handleDelete(record)}
                    okText="Yes"
                    cancelText="No"
                  >
                    <Button
                      type="text"
                      size="small"
                      disabled={!isEmpty(newRecord)}
                    >
                      <DeleteFilled />
                    </Button>
                  </Popconfirm>
                </div>
              </>
            )}
          </Space>
        );
      },
    },
  ];

  return (
    <>
      {contextHolder}
      <Row className="h-full">
        <Col span={24}>
          <Card
            title="Customer Map"
            className="h-full"
            extra={
              <TableActions
                multipleFilters={multipleFilters}
                isDeleted={isDeleted}
                newRecord={newRecord}
                handleNewRow={handleNewRow}
                entryCount={entryCount}
                handleSyncConfirm={handleSyncConfirm}
                sortBy={sortBy}
                sortOrder={sortOrder}
              />
            }
          >
            <div className="flex justify-end">
              <DataFilters
                clearFilters={clearFilters}
                setIsDeleted={setIsDeleted}
              />
            </div>

            <div className="flex justify-start items-center pt-3 gap-4 h-auto">
              <div className="flex gap-2 justify-start items-center">
                {multipleFilters &&
                  multipleFilters.map((filter) => {
                    return (
                      <Button
                        type="link"
                        key={filter.searchKey}
                        className="border border-ncr-brand-dark-teal rounded-lg hover:border-ncr-brand-dark-teal"
                      >
                        <span className="capitalize text-sm">
                          {filter.searchKey === 'assetClass' && 'Class'}
                          {filter.searchKey === 'hasProductId' && 'ProductId'}
                          {filter.searchKey !== 'assetClass' &&
                            filter.searchKey !== 'hasProductId' &&
                            filter.searchKey}
                          :
                        </span>
                        <span className="pl-2 capitalize font-semibold">
                          {filter.searchValue === 'false'
                            ? 'Blank'
                            : filter.searchValue}
                        </span>
                        <CloseCircleOutlined
                          onClick={() =>
                            handleClearSingleFilter(filter.searchKey)
                          }
                        />
                      </Button>
                    );
                  })}
              </div>
              <div className="flex gap-2 self-center">
                {multipleFilters && multipleFilters.length > 1 && (
                  <Button type="primary" onClick={handleClearAll}>
                    <span className="capitalize font-semibold text-xs">
                      Clear All
                    </span>
                    <CloseCircleOutlined onClick={() => handleClearAll()} />
                  </Button>
                )}
              </div>
            </div>

            <div className="customer-map-table-wrapper pt-3">
              <Table
                rowHoverable={false}
                columns={columns}
                rowKey={(record) => record.id!}
                dataSource={customerMapData}
                loading={isLoading}
                onChange={handleChange}
                locale={{
                  emptyText: <Empty description="No customer map data" />,
                }}
                className="customer-map-table"
                id="customer-map-table"
                size="large"
                pagination={{
                  defaultPageSize,
                  current: page + 1,
                  pageSize,
                  total: Number(customerMap?.headers['x-total-count']),
                  pageSizeOptions: ['20', '50', '100'],
                  showSizeChanger: {
                    showSearch: false,
                  },
                  hideOnSinglePage: false,
                }}
                getPopupContainer={() =>
                  document.querySelector(
                    '.customer-map-table-wrapper'
                  ) as HTMLElement
                }
              />
            </div>
          </Card>
        </Col>
      </Row>
      <AuditTrailModal
        auditTrail={auditTrail}
        setAuditTrail={setAuditTrail}
        auditRecord={auditRecord}
        searchFields={[
          { id: 'coverage', value: 'Coverage' },
          { id: 'quoteNbr', value: 'Quote Number' },
          { id: 'executionStatus', value: 'Execution Status' },
          { id: 'uploadedBy', value: 'Uploaded By' },
          { id: 'uploadedAt', value: 'Uploaded At' },
        ]}
      />
    </>
  );
};

export default CustomerMapTable;
