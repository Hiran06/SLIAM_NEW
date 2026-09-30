/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-underscore-dangle */
import { forwardRef, useEffect, useImperativeHandle, useState } from 'react';

import {
  DeleteFilled,
  EditFilled,
  ExclamationCircleFilled,
} from '@ant-design/icons';
import { useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Empty,
  Form,
  Input,
  Popconfirm,
  Space,
  AutoComplete,
  Modal,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { AxiosError } from 'axios';
import { useBlocker } from 'react-router-dom';

import AuditTrailModal from './AuditTrailModal';
import { customerMapValidation } from './customerMapValidations';
import TableActions from './TableActions';
import TableCustomerMapColFilters from './TableCustomerMapColFilters';
import useAuth from '../../hooks/useAuth';
import { useMultipleFilters } from '../../hooks/useMultipleFilters';
import { useUpdateCustomerMap } from '../../hooks/mutations/customer-map/useUpdateCustomerMap';
import { useDeleteCustomerMap } from '../../hooks/mutations/customer-map/useDeleteCustomerMap';
import { useAddCustomerMap } from '../../hooks/mutations/customer-map/useAddCustomerMap';
import { useSyncCustomerMap } from '../../hooks/mutations/customer-map/useSyncCustomerMap';
import { useCustomerMap } from '../../hooks/queries/customer-map/useCustomerMap';
import { useCustomerMapLookup } from '../../hooks/queries/customer-map/useCustomerMapLookup';
import { useServiceRowLookup } from '../../hooks/queries/customer-map/useServiceRowLookup';
import { type CustomerMapType } from '../../models/CustomerMap';
import { isEmpty, setValidationErrors } from '../../utils/helpers';
import GenericTable, { sortableTitle } from '../comman/GenericTable';
import { useTableState } from '../../hooks/useTableState';
import { useNotificationWithIcon } from '../../hooks/useNotificationWithIcon';

type CustomerMapTableProps = {
  isdeleted: boolean;
  onEntryCountChange?: (count: number) => void;
};

export type CustomerMapTableRef = {
  showSyncConfirm: (onProceed: () => void) => void;
};

const CustomerMapTable = forwardRef<CustomerMapTableRef, CustomerMapTableProps>(
  ({ isdeleted, onEntryCountChange }, ref) => {
    const { openNotificationWithIcon, contextHolder } =
      useNotificationWithIcon();
    const tableState = useTableState({
      defaultSortBy: 'customerNbr',
      defaultSortOrder: 'desc',
    });
    const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
    const userDetails = useAuth();

    const queryClient = useQueryClient();
    const updateMutation = useUpdateCustomerMap();
    const deleteMutation = useDeleteCustomerMap();
    const addMutation = useAddCustomerMap();
    const syncMutation = useSyncCustomerMap();
    const [auditTrail, setAuditTrail] = useState(false);
    const [auditRecord, setAuditRecord] = useState<CustomerMapType>(null!);
    const [newRecord, setNewRecord] = useState<CustomerMapType>(
      {} as CustomerMapType
    );
    const [entryCount, setEntryCount] = useState(0);

    useEffect(() => {
      onEntryCountChange?.(entryCount);
    }, [entryCount]);

    const [customerMapData, setCustomerMapData] = useState<CustomerMapType[]>(
      [] as CustomerMapType[]
    );
    // const [filters, setFilters] = useState('');
    const [validationsErr, setValidationErr] = useState<{
      [key: string]: string;
    }>();
    const [serviceNbr, setServiceNbr] = useState<string | undefined>();

    const {
      multipleFilters,
      setMultipleFilters,
      handleClearAll,
      handleClearSingleFilter,
    } = useMultipleFilters();

    // prevent navagation when there are unsaved changes
    const blocker = useBlocker(entryCount > 0);
    const [modal, modalContextHolder] = Modal.useModal();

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
    } = useCustomerMap(
      page,
      pageSize,
      isdeleted,
      multipleFilters,
      sortBy,
      sortOrder
    );

    const {
      data: customerMapLookup,
      isFetching: customerMapLookupFetching,
      refetch: customerMapLookupRefetch,
    } = useCustomerMapLookup();

    const {
      data: serviceRowLookup,
      isFetching: serviceRowLookupFetching,
      // refetch: serviceRowLookupRefetch,
    } = useServiceRowLookup(serviceNbr);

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
      tableState.handlePageChange(pagination);
    };

    const clearFilters = () => {
      queryClient.invalidateQueries({ queryKey: ['customer-map'] });
      tableState.tableRefresh();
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
        openNotificationWithIcon(
          'info',
          'Info',
          'No changes detected to update'
        );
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
          tableState.tableRefresh();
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
          if (axiosError.response?.status === 429) {
            openNotificationWithIcon(
              'error',
              'Error',
              (axiosError.response.data as { message?: string })?.message ||
                'Automation sync is already in progress. Please wait for it to complete.'
            );
            return;
          }
          openNotificationWithIcon(
            'error',
            'Error',
            `Failed to sync customer map entry: ${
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
      });
      if (blocker.state === 'blocked') {
        blocker.proceed();
      }
    };

    useImperativeHandle(ref, () => ({
      showSyncConfirm: (onProceed: () => void) => {
        modal.confirm({
          title: 'Unsync changes detected',
          icon: <ExclamationCircleFilled />,
          content: (
            <p>
              You have unsynced changes. <br />
              Please click <b>Sync</b> before switching tabs.
            </p>
          ),
          okCancel: true,
          okText: `Sync${entryCount > 0 ? ` (${entryCount})` : ''}`,
          onOk: () => {
            handleSyncConfirm();
            onProceed();
          },
          onCancel: () => {},
        });
      },
    }));

    const handleAuditLog = (id: string) => {
      const customerMapRow = customerMap?.data.find(
        (row: CustomerMapType) => row.id === id
      );
      setAuditRecord(customerMapRow);
      setAuditTrail(true);
    };

    useEffect(() => {
      tableState.tableRefresh();
      setNewRecord({} as CustomerMapType);
      setValidationErr({});
    }, [multipleFilters]);

    const handleSort = (column: string) => {
      setNewRecord({} as CustomerMapType);
      setValidationErr({});
      tableState.handleSort(column);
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
        title: sortableTitle(
          'Class (First 4 digit of Prod ID)',
          'assetClass',
          sortBy,
          sortOrder,
          handleSort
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
                onChange={(e) =>
                  handleValueChange(e.target.value, 'assetClass')
                }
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
        title: sortableTitle(
          'Product ID',
          'productId',
          sortBy,
          sortOrder,
          handleSort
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
                  getPopupContainer={() =>
                    document.querySelector(
                      `.customer-map-table-wrapper-${
                        isdeleted ? 'inactive' : 'active'
                      }`
                    ) as HTMLElement
                  }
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
        title: sortableTitle(
          'Service ID',
          'serviceId.serviceNbr',
          sortBy,
          sortOrder,
          handleSort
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
                  showSearch={{ filterOption: true }}
                  notFoundContent="No suggestions available"
                  options={Array.from(
                    customerMapLookup?.data?.serviceNbrs || [],
                    (x) => ({ label: x, value: x })
                  )}
                  placeholder="Enter Service ID"
                  defaultValue={newRecord?.serviceId?.serviceNbr}
                  getPopupContainer={() =>
                    document.querySelector(
                      `.customer-map-table-wrapper-${
                        isdeleted ? 'inactive' : 'active'
                      }`
                    ) as HTMLElement
                  }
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
            <div className="whitespace-nowrap">
              {record.serviceId.serviceNbr}
            </div>
          ),
      },
      {
        title: sortableTitle(
          'Service Description',
          'serviceId.serviceDescription',
          sortBy,
          sortOrder,
          handleSort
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
        title: sortableTitle(
          'Annual Rate',
          'annualRate',
          sortBy,
          sortOrder,
          handleSort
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
                onChange={(e) =>
                  handleValueChange(e.target.value, 'annualRate')
                }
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
        title: sortableTitle(
          'Coverage',
          'coverage',
          sortBy,
          sortOrder,
          handleSort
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
            <Form.Item
              style={{ margin: '-5px', width: 160, minWidth: 150, zIndex: 1 }}
            >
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
                  getPopupContainer={() =>
                    document.querySelector(
                      `.customer-map-table-wrapper-${
                        isdeleted ? 'inactive' : 'active'
                      }`
                    ) as HTMLElement
                  }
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
            <span>{record.coverage}</span>
          ),
      },
      {
        title: sortableTitle(
          'Customer Nbr',
          'customerNbr',
          sortBy,
          sortOrder,
          handleSort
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
                onChange={(e) =>
                  handleValueChange(e.target.value, 'customerNbr')
                }
              />
              {validationsErr?.customerNbr && (
                <span className="text-red-500 text-xs">
                  {validationsErr.customerNbr}
                </span>
              )}
            </Form.Item>
          ) : (
            <span>{record.customerNbr}</span>
          ),
      },
      {
        title: sortableTitle(
          'Quote Nbr',
          'quoteNbr',
          sortBy,
          sortOrder,
          handleSort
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
            <div className="whitespace-nowrap">{record.quoteNbr}</div>
          ),
      },
      {
        title: sortableTitle(
          'Service Type',
          'serviceId.serviceType',
          sortBy,
          sortOrder,
          handleSort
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
            <span>{record.serviceId.serviceType}</span>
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
      <div className="bg-white p-4 rounded-xl">
        {contextHolder}
        {modalContextHolder}
        <div className="flex justify-end">
          <TableActions
            multipleFilters={multipleFilters}
            isdeleted={isdeleted}
            newRecord={newRecord}
            handleNewRow={handleNewRow}
            entryCount={entryCount}
            handleSyncConfirm={handleSyncConfirm}
            sortBy={sortBy}
            sortOrder={sortOrder}
          />
        </div>
        <GenericTable<CustomerMapType>
          columns={columns}
          dataSource={customerMapData}
          rowKey={(record) => record.id!}
          totalCount={Number(customerMap?.headers['x-total-count'])}
          loading={isLoading}
          page={page}
          pageSize={pageSize}
          defaultPageSize={defaultPageSize}
          onPageChange={handleChange}
          sortBy={sortBy}
          sortOrder={sortOrder}
          onSort={handleSort}
          locale={{
            emptyText: <Empty description="No customer map data" />,
          }}
          className="customer-map-table"
          id={`customer-map-table-${isdeleted ? 'inactive' : 'active'}`}
          wrapperClassName={`customer-map-table-wrapper-${
            isdeleted ? 'inactive' : 'active'
          }`}
          popupContainerSelector={`.customer-map-table-wrapper-${
            isdeleted ? 'inactive' : 'active'
          }`}
          filterChips={{
            multipleFilters,
            onClearFilter: handleClearSingleFilter,
            onClearAll: handleClearAll,
            formatLabel: (key) => {
              if (key === 'assetClass') return 'Class';
              if (key === 'hasProductId') return 'ProductId';
              return key;
            },
            formatValue: (_, value) => (value === 'false' ? 'Blank' : value),
          }}
        />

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
      </div>
    );
  }
);

CustomerMapTable.displayName = 'CustomerMapTable';

export default CustomerMapTable;
