/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-underscore-dangle */
/* eslint-disable jsx-a11y/no-static-element-interactions */
import React, { useEffect, useState } from 'react';

import {
  CloseCircleOutlined,
  DeleteFilled,
  EditFilled,
  ExclamationCircleFilled,
  SearchOutlined,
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
  Checkbox,
  AutoComplete,
  Modal,
} from 'antd';
import { CheckboxChangeEvent } from 'antd/es/checkbox';
import type { ColumnsType } from 'antd/es/table';
import Tooltip from 'antd/es/tooltip';
import { AxiosError } from 'axios';
import { useBlocker } from 'react-router-dom';
import { z } from 'zod/v4';

import AuditTrailModal from './AuditTrailModal';
import DataFilters from './DataFilters';
import TableActions from './TableActions';
import CustomerMapService from '../../APIServices/CustomerMapService';
import { type CustomerMapType } from '../../models/CustomerMap';
import {
  checkSearchKeyExists,
  generateSearchQuery,
  isEmpty,
} from '../../utils/helpers';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

type CustomerMapTableProps = {
  openNotificationWithIcon: (
    type: NotificationType,
    title: string,
    description: React.ReactNode
  ) => void;
};

type FilterDropdownProps = {
  close: () => void;
};

type MultiFilters = {
  searchKey: string;
  searchValue: string;
};

const FilterDropdown = (
  props: FilterDropdownProps,
  dataIndex: string,
  title: string,
  setMultipleFilters: React.Dispatch<
    React.SetStateAction<MultiFilters[] | null>
  >,
  multipleFilters: MultiFilters[] | null
) => {
  const [searchInput, setSearchInput] = useState('');
  const [blankProductId, setBlankProductId] = useState(false);
  const { close } = props;

  const handleOnChange = () => {
    // encodeURIComponent(e.target.value.trim());

    setMultipleFilters((prevState) => {
      if (searchInput !== '') {
        return prevState
          ? [...prevState, { searchKey: dataIndex, searchValue: searchInput }]
          : [{ searchKey: dataIndex, searchValue: searchInput }];
      }
      if (searchInput === '' && prevState) {
        const updatedFilters = prevState?.filter(
          (record) => record.searchKey !== dataIndex
        );
        return updatedFilters.length > 0 ? updatedFilters : null;
      }
      return prevState;
    });
    close();
  };

  useEffect(() => {
    if (multipleFilters && multipleFilters.length > 0) {
      const exist = multipleFilters.findIndex(
        (element) => element.searchKey === dataIndex
      );
      if (exist > -1) {
        setSearchInput('');
      }
      if (exist === -1 && dataIndex === 'productId') {
        setBlankProductId(false);
      }
    } else {
      setSearchInput('');
      setBlankProductId(false);
    }
  }, [multipleFilters]);

  const onProductIdEmptyChange = (e: CheckboxChangeEvent) => {
    setMultipleFilters((prevState) => {
      return prevState
        ? [...prevState, { searchKey: 'hasProductId', searchValue: 'false' }]
        : [{ searchKey: 'hasProductId', searchValue: 'false' }];
    });
    setBlankProductId(true);
    close();
  };

  return (
    <div style={{ padding: 8 }} onKeyDown={(e) => e.stopPropagation()}>
      {dataIndex === 'productId' && (
        <Checkbox
          checked={blankProductId}
          onChange={onProductIdEmptyChange}
          style={{ padding: 8 }}
          disabled={
            searchInput !== '' ||
            checkSearchKeyExists(dataIndex, multipleFilters) ||
            checkSearchKeyExists('hasProductId', multipleFilters)
          }
        >
          Show blank PID entries
        </Checkbox>
      )}
      <Input
        placeholder={`Search ${title}`}
        className="my-1 flex"
        allowClear
        prefix={<SearchOutlined />}
        disabled={
          checkSearchKeyExists(dataIndex, multipleFilters) ||
          checkSearchKeyExists('hasProductId', multipleFilters)
        }
        value={searchInput}
        onChange={(e) => setSearchInput(e.target.value)}
      />
      <Button
        type="primary"
        onClick={() => handleOnChange()}
        size="small"
        style={{ width: '100%' }}
        disabled={
          checkSearchKeyExists(dataIndex, multipleFilters) ||
          checkSearchKeyExists('hasProductId', multipleFilters)
        }
      >
        Search
      </Button>
    </div>
  );
};

const TableHeader = ({
  title,
  sortOrder,
  column,
  sortBy,
}: {
  title: string;
  sortOrder: string;
  column: string;
  sortBy: string;
}) => {
  const tooltipTitle = () => {
    if (sortOrder === '' || sortBy !== column) return 'sort descending';
    if (sortOrder === 'desc' && sortBy === column) return 'sort ascending';
    if (sortOrder === 'asc' && sortBy === column) return 'cancel sort';
  };

  return (
    <Tooltip title={`Click to ${tooltipTitle()}`}>
      <div className="flex items-center">
        <span className="select-none">{title}</span>
        <span className="ant-table-column-sorter-inner ml-2 text-gray-400">
          <span
            role="presentation"
            aria-label="caret-up"
            className={`anticon anticon-caret-up ant-table-column-sorter-up ${
              sortOrder === 'asc' && sortBy === column ? 'active' : ''
            }`}
          >
            <svg
              viewBox="0 0 1024 1024"
              focusable="false"
              data-icon="caret-up"
              width="1em"
              height="1em"
              fill="currentColor"
              aria-hidden="true"
            >
              <path d="M858.9 689L530.5 308.2c-9.4-10.9-27.5-10.9-37 0L165.1 689c-12.2 14.2-1.2 35 18.5 35h656.8c19.7 0 30.7-20.8 18.5-35z" />
            </svg>
          </span>
          <span
            role="presentation"
            aria-label="caret-down"
            className={`anticon anticon-caret-up ant-table-column-sorter-down ${
              sortOrder === 'desc' && sortBy === column ? 'active' : ''
            }`}
          >
            <svg
              viewBox="0 0 1024 1024"
              focusable="false"
              data-icon="caret-down"
              width="1em"
              height="1em"
              fill="currentColor"
              aria-hidden="true"
            >
              <path d="M840.4 300H183.6c-19.7 0-30.7 20.8-18.5 35l328.4 380.8c9.4 10.9 27.5 10.9 37 0L858.9 335c12.2-14.2 1.2-35-18.5-35z" />
            </svg>
          </span>
        </span>
      </div>
    </Tooltip>
  );
};

const CustomerMapTable = ({
  openNotificationWithIcon,
}: CustomerMapTableProps) => {
  const [auditTrail, setAuditTrail] = useState(false);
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
    mutationFn: CustomerMapService.postAutomationRule,
  });
  const [isDeleted, setIsDeleted] = useState('false');
  const [auditRecord, setAuditRecord] = useState<CustomerMapType>(null!);
  const [newRecord, setNewRecord] = useState<CustomerMapType>(
    {} as CustomerMapType
  );
  const [entryCount, setEntryCount] = useState(0);
  const [customerMapData, setCustomerMapData] = useState<CustomerMapType[]>(
    [] as CustomerMapType[]
  );
  const queryClient = useQueryClient();
  const [page, setPage] = React.useState(0);
  const [pageSize, setPageSize] = React.useState(10);
  const [filters, setFilters] = useState('');
  const [multipleFilters, setMultipleFilters] = useState<MultiFilters[] | null>(
    null
  );
  const [validationsErr, setValidationErr] = useState<{
    [key: string]: string;
  }>();

  const [serviceNbr, setServiceNbr] = useState<string | undefined>();
  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  // prevent navagation when there are unsaved changes
  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) =>
      entryCount > 0 && currentLocation.pathname !== nextLocation.pathname
  );
  const [modal, contextHolder] = Modal.useModal();

  // validations
  const customerMapValidation = z.object({
    id: z.string().optional(),
    assetClass: z
      .string()
      .nonempty({ message: 'Asset class is required' })
      .min(1, { message: 'Asset class should atleast have 1 characters' })
      .max(4, {
        message: 'Asset class should not exceed 4 characters long',
      }),
    productId: z.union([
      z
        .string()
        .min(5, {
          message: 'Product ID should atleast be 5 characters long',
        })
        .max(15, {
          message: 'Product ID should not exceed 15 characters long',
        }),
      z.literal(''),
    ]),
    serviceId: z.object({
      serviceNbr: z
        .string()
        .nonempty({ message: 'Service ID is required' })
        .min(5, { message: 'Service ID should atleast be 5 characters long' })
        .max(15, {
          message: 'Service ID should not exceed 15 characters long',
        }),
    }),
    annualRate: z
      .string()
      .refine(
        (val) => {
          // Check if not empty and is a valid positive number format
          return (
            val.trim() !== '' &&
            !/[eE]/.test(val) &&
            !/^-/.test(val) &&
            (val === '0' || !/^0\d/.test(val)) &&
            /^(0|[1-9]\d*)(\.\d+)?$/.test(val)
          );
        },
        {
          message:
            'Annual Rate must be a non-empty, positive number without leading zeros or scientific notation',
        }
      )
      .transform((val) => Number(val)),
    coverage: z
      .string()
      .nonempty({ message: 'Coverage is required' })
      .min(1, {
        message: 'Coverage should atleast be 1 characters long',
      })
      .max(15, {
        message: 'Coverage should not exceed 15 characters long',
      }),
    customerNbr: z
      .string()
      .nonempty({ message: 'Customer Nbr is required' })
      .min(2, {
        message: 'Customer Nbr should atleast be 2 characters long',
      })
      .max(15, {
        message: 'Customer Nbr should not exceed 15 characters long',
      }),
    quoteNbr: z
      .string()
      .nonempty({ message: 'Quote Nbr is required' })
      .min(1, {
        message: 'Quote Nbr should atleast be 1 characters long',
      })
      .max(15, {
        message: 'Quote Nbr should not exceed 16 characters long',
      }),
  });

  const handleValidation = (formObjectValues: CustomerMapType) => {
    const validationResult = customerMapValidation.safeParse(formObjectValues);

    const invalidFields: { [key: string]: string } = {};
    if (!validationResult.success && validationResult.error) {
      Object.keys(validationResult.error.format()).forEach((key) => {
        const formattedError = validationResult.error.format();
        const error = formattedError[key as keyof typeof formattedError];
        if (error && '_errors' in error) {
          // eslint-disable-next-line no-underscore-dangle
          invalidFields[key] = error._errors.join(', ');
        }
        if (error && 'serviceNbr' in error) {
          if (error.serviceNbr) {
            // eslint-disable-next-line no-underscore-dangle
            invalidFields.serviceNbr = error.serviceNbr._errors.join(', ');
          }
          /* if (error.serviceDescription) {
            // eslint-disable-next-line no-underscore-dangle
            invalidFields.serviceDescription =
              error.serviceDescription._errors.join(', ');
          } */
        }
      });
    }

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
      filters,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      CustomerMapService.getCustomerMap(
        page,
        pageSize,
        isDeleted,
        filters,
        sortBy,
        sortOrder
      ),
  });

  const { data: customerMapLookup } = useQuery({
    queryKey: ['customer-map-lookup'],
    queryFn: () => CustomerMapService.getCustomerMapLookup(),
    staleTime: 0,
  });

  const {
    data: serviceRowLookup,
    refetch: serviceLookupRefetch,
    isLoading: serviceLookupLoading,
  } = useQuery({
    queryKey: ['service-row-lookup', serviceNbr],
    queryFn: () => CustomerMapService.getServiceMapByServiceNbr(serviceNbr),
    enabled: !!serviceNbr,
    staleTime: 0,
  });

  React.useEffect(() => {
    if (customerMap?.data) {
      setCustomerMapData(customerMap.data);
    }
  }, [customerMap]);

  React.useEffect(() => {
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
    setPageSize(10);
  };

  const handleMultiSearch = () => {
    tableRefresh();
    multipleFilters && setFilters(generateSearchQuery(multipleFilters));
  };

  useEffect(() => {
    if (multipleFilters) {
      handleMultiSearch();
    } else {
      setFilters('');
    }
  }, [multipleFilters]);

  const handleChange = (pagination: any) => {
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

  const clearFilters = () => {
    queryClient.invalidateQueries({ queryKey: ['customer-map'] });
    tableRefresh();
    setFilters('');
    setMultipleFilters(null);
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
    refetch();
  };

  const confirmDelete = (record: CustomerMapType) => {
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

  const handleAdd = () => {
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

  const handleValueChange = async (value: string, key: string) => {
    /* if (key.includes('.')) {
      const [parentKey, childKey] = key.split('.');
      // eslint-disable-next-line no-prototype-builtins
      if (Object.prototype.hasOwnProperty.call(newRecord, parentKey)) {
        setNewRecord({
          ...newRecord,
          [parentKey]: {
            ...newRecord[parentKey],
            [childKey]: value,
          },
        });
      } else {
        setNewRecord({
          ...newRecord,
          [parentKey]: { ...newRecord[parentKey], [childKey]: value },
        });
      }
    } else {
      setNewRecord({ ...newRecord, [key]: value });
    } */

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

  const handleSave = () => {
    if (!handleValidation(newRecord)) {
      return;
    }

    addMutation.mutate(
      { ...newRecord, createdBy: 'ncr-admin', updatedBy: 'ncr-admin' },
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
          return openNotificationWithIcon(
            'error',
            'Error',
            `Failed to update customer map entry: ${axiosError.response?.data?.message}`
          );
        },
      }
    );
  };

  const handleUpdate = (id: string) => {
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
    console.log('newRecord', newRecord);
    updateMutation.mutate(
      { ...newRecord, createdBy: 'ncr-admin', updatedBy: 'ncr-admin' },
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
          return openNotificationWithIcon(
            'error',
            'Error',
            `Failed to update customer map entry: ${axiosError.response?.data?.message}`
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
  };

  const handleSyncConfirm = () => {
    syncMutation.mutate(true, {
      onSuccess: () => {
        refetch();
        setEntryCount(0);
        // to update values in asset entitlement service mapping modal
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
        return openNotificationWithIcon(
          'error',
          'Error',
          `Failed to sync customer map entry: ${axiosError.response?.data?.message}`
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

  const handleClearSingleFilter = (searchKey: string) => {
    const updatedFilters = multipleFilters?.filter(
      (record) => record.searchKey !== searchKey
    );
    tableRefresh();
    setMultipleFilters(updatedFilters?.length ? updatedFilters : null);
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
  };

  const handleClearAll = () => {
    tableRefresh();
    setMultipleFilters(null);
    setNewRecord({} as CustomerMapType);
    setValidationErr({});
  };

  const handleSort = (column: string) => {
    if (sortBy === column && sortOrder === '') {
      setSortOrder('desc');
      return;
    }
    if (sortBy === column && sortOrder === 'desc') {
      setSortOrder('asc');
      return;
    }
    if (sortBy === column && sortOrder === 'asc') {
      setSortBy('');
      setSortOrder('');
      return;
    }
    if (sortBy !== column && sortOrder === '') {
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
          <TableHeader
            title="Class (First 4 digit of Prod ID)"
            sortOrder={sortOrder}
            column="assetClass"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'assetClass',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'assetClass',
          'Class (First 4 digit of Prod ID)',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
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
          <TableHeader
            title="Product ID"
            sortOrder={sortOrder}
            column="productId"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'productId',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'productId',
          'Product ID',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
      render: (record: CustomerMapType) =>
        !record.assetClass && !record.productId ? (
          <Form.Item style={{ margin: '-5px', width: 160 }}>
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
            {/*  <Input
              status={validationsErr?.productId ? 'error' : ''}
              placeholder="Enter Product ID"
              defaultValue={record.productId}
              onChange={(e) => handleValueChange('productId', e.target.value)}
            /> */}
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
          <TableHeader
            title="Service ID"
            sortOrder={sortOrder}
            column="serviceId.serviceNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'serviceId',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'serviceId',
          'Service ID',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
      render: (record: CustomerMapType) =>
        !record.serviceId?.serviceNbr ? (
          <Form.Item style={{ margin: '-5px', width: 160 }}>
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
            {validationsErr?.serviceNbr && (
              <span className="text-red-500 text-xs">
                {validationsErr.serviceNbr}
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
          <TableHeader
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
            <Input
              placeholder="Autofill based on Service ID"
              value={newRecord?.serviceId?.serviceDescription}
              readOnly
            />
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
          <TableHeader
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
              defaultValue={newRecord.annualRate}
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
          <TableHeader
            title="Coverage"
            sortOrder={sortOrder}
            column="coverage"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'coverage',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'coverage',
          'Coverage',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
      render: (record: CustomerMapType) =>
        !record.coverage || newRecord?.id === record.id ? (
          <Form.Item style={{ margin: '-5px', width: 160 }}>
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
            {/* <Input
              status={validationsErr?.coverage ? 'error' : ''}
              placeholder="Enter Coverage"
              defaultValue={record.coverage}
              onChange={(e) => handleValueChange('coverage', e.target.value)}
            /> */}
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
          <TableHeader
            title="Customer Nbr"
            sortOrder={sortOrder}
            column="customerNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'customerNbr',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'customerNbr',
          'Customer Number',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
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
          <TableHeader
            title="Quote Nbr"
            sortOrder={sortOrder}
            column="quoteNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'quoteNbr',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'quoteNbr',
          'Quote Number',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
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
          <TableHeader
            title="Service Type"
            sortOrder={sortOrder}
            column="serviceId.serviceType"
            sortBy={sortBy}
          />
        </div>
      ),
      key: 'serviceType',
      filterDropdown: (props) =>
        FilterDropdown(
          props,
          'serviceType',
          'Service Type',
          setMultipleFilters,
          multipleFilters
        ),
      filterSearch: true,
      render: (record: CustomerMapType) =>
        !record.serviceId.serviceType ? (
          <Form.Item style={{ margin: '-5px', width: 150 }}>
            <Input
              placeholder="Autofill based on Service ID"
              value={newRecord?.serviceId?.serviceType}
              readOnly
            />
          </Form.Item>
        ) : (
          <div className="text-right">{record.serviceId.serviceType}</div>
        ),
    },
    {
      title: 'Actions',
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
                  onClick={() =>
                    setNewRecord({
                      ...record,
                      // No need for explicit conversion since annualRate can be number or string
                    })
                  }
                >
                  <EditFilled />
                </Button>
                <div>
                  <Popconfirm
                    placement="topRight"
                    title="Are you sure to delete this entry?"
                    onConfirm={() => confirmDelete(record)}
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
      key: 'actions',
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
                filters={filters}
                isDeleted={isDeleted}
                newRecord={newRecord}
                handleAdd={handleAdd}
                entryCount={entryCount}
                handleSyncConfirm={handleSyncConfirm}
                sortBy={sortBy}
                sortOrder={sortOrder}
                /* handleAdd={handleAdd}
                entryCount={entryCount}
                handleSyncConfirm={handleSyncConfirm} */
              />
            }
          >
            <div className="flex justify-end">
              <DataFilters
                tableRefresh={tableRefresh}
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
                  defaultPageSize: 10,
                  current: page + 1,
                  pageSize,
                  total: Number(customerMap?.headers['x-total-count']),
                  pageSizeOptions: ['10', '20', '50', '100'],
                  showSizeChanger: {
                    showSearch: false,
                  },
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
