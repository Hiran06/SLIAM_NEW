import { useRef } from 'react';

import { Alert, Form, Input, Modal, Select } from 'antd';
import { isAxiosError } from 'axios';

import { useUpdateManualUpdateRequestStatus } from '../../../hooks/mutations/control-panel/useUpdateManualUpdateRequestStatus';
import {
  MANUAL_UPDATE_STATUSES,
  ManualUpdateControlPanelRow,
  ManualUpdateStatus,
} from '../../../models/ManualUpdateControlPanel';

interface StatusUpdateFormValues {
  status: ManualUpdateStatus;
  closeNotes?: string;
}

interface MacRequestStatusUpdateModalProps {
  request: ManualUpdateControlPanelRow;
  onCancel: () => void;
  onSaved: () => void;
}

const MacRequestStatusUpdateModal = ({
  request,
  onCancel,
  onSaved,
}: MacRequestStatusUpdateModalProps) => {
  const [form] = Form.useForm<StatusUpdateFormValues>();
  const mutation = useUpdateManualUpdateRequestStatus();
  const submitting = useRef(false);
  const selectedStatus = Form.useWatch('status', form) ?? request.status;
  const closeNotes =
    Form.useWatch('closeNotes', form) ?? request.closeNotes ?? '';
  const isClosing =
    selectedStatus === 'Completed' || selectedStatus === 'Canceled';
  const unchanged =
    selectedStatus === request.status &&
    (!isClosing || closeNotes.trim() === (request.closeNotes ?? '').trim());
  const serverMessage = isAxiosError<{ message?: string }>(mutation.error)
    ? mutation.error.response?.data?.message
    : undefined;

  const handleSave = (values: StatusUpdateFormValues) => {
    if (!request.id || unchanged || mutation.isPending || submitting.current)
      return;

    submitting.current = true;
    const closing =
      values.status === 'Completed' || values.status === 'Canceled';
    mutation.mutate(
      {
        id: request.id,
        status: values.status,
        ...(closing ? { closeNotes: values.closeNotes?.trim() } : {}),
      },
      {
        onSuccess: onSaved,
        onSettled: () => {
          submitting.current = false;
        },
      }
    );
  };

  return (
    <Modal
      title={
        <span className="block pr-6 break-words">
          Update MAC Request: {request.id}
        </span>
      }
      open
      width={520}
      okText="Save"
      onOk={() => form.submit()}
      onCancel={() => {
        if (!mutation.isPending && !submitting.current) onCancel();
      }}
      confirmLoading={mutation.isPending}
      okButtonProps={{ disabled: unchanged || !request.id }}
      cancelButtonProps={{ disabled: mutation.isPending }}
      closable={!mutation.isPending}
      keyboard={!mutation.isPending}
      mask={{ closable: !mutation.isPending }}
      destroyOnHidden
    >
      {mutation.isError && (
        <Alert
          className="mb-4"
          type="error"
          showIcon
          title={
            serverMessage ||
            'Failed to update MAC request status. Please try again.'
          }
        />
      )}
      <Form<StatusUpdateFormValues>
        form={form}
        name="mac-request-status-update"
        layout="vertical"
        disabled={mutation.isPending}
        initialValues={{
          status: request.status ?? undefined,
          closeNotes: request.closeNotes ?? '',
        }}
        onFinish={handleSave}
        onValuesChange={() => {
          if (mutation.isError) mutation.reset();
        }}
      >
        <Form.Item
          name="status"
          label="Status"
          rules={[{ required: true, message: 'Select a status.' }]}
        >
          <Select
            autoFocus
            options={MANUAL_UPDATE_STATUSES.map((value) => ({
              label: value,
              value,
            }))}
          />
        </Form.Item>
        {isClosing && (
          <Form.Item
            name="closeNotes"
            label="Close Notes"
            validateFirst
            rules={[
              {
                required: true,
                whitespace: true,
                message:
                  'Close notes are required to complete or cancel a MAC request.',
              },
              {
                transform: (value: string | undefined) => value?.trim(),
                min: 5,
                max: 500,
                message: 'Close notes must be between 5 and 500 characters.',
              },
            ]}
          >
            <Input.TextArea rows={4} maxLength={500} showCount />
          </Form.Item>
        )}
      </Form>
    </Modal>
  );
};

export default MacRequestStatusUpdateModal;
