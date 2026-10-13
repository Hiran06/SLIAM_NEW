import { Button, Drawer, Form, Input } from 'antd';

import { AssetEntitlementAction } from '../../../hooks/useAssetEntitlementAction';

interface AssetEntitlementActionDrawerProps {
  action: AssetEntitlementAction;
}

const AssetEntitlementActionDrawer = ({
  action,
}: AssetEntitlementActionDrawerProps) => {
  const {
    actionType,
    isDrawerOpen,
    currentAsset,
    canSubmit,
    requesterNote,
    noteError,
    setRequesterNote,
    isSubmitting,
    closeDrawer,
    submit,
  } = action;
  const noteInputId = `${actionType.toLowerCase()}-requester-note`;
  const siteNumber =
    currentAsset &&
    'ncrSiteId' in currentAsset &&
    typeof currentAsset.ncrSiteId === 'string'
      ? currentAsset.ncrSiteId
      : currentAsset?.site?.ncrSiteId || '';

  return (
    <Drawer
      destroyOnHidden
      keyboard={false}
      title={actionType === 'ADD' ? 'Add Entitlements' : 'Cancel Entitlements'}
      closable={isSubmitting ? false : { 'aria-label': 'Close Button' }}
      mask={{ closable: false }}
      onClose={closeDrawer}
      open={isDrawerOpen}
      styles={{ body: { display: 'flex', flexDirection: 'column' } }}
      size="min(480px, 100vw)"
    >
      {currentAsset && (
        <div className="flex flex-col gap-4 h-full">
          <div className="flex flex-col gap-2">
            <div className="flex justify-between gap-4">
              <p className="shrink-0">Service Tag</p>
              <p className="min-w-0 break-words text-right">
                {currentAsset.serviceTag || ''}
              </p>
            </div>
            <div className="flex justify-between gap-4">
              <p className="shrink-0">Serial Number</p>
              <p className="min-w-0 break-words text-right">
                {currentAsset.serialNbr || ''}
              </p>
            </div>
            <div className="flex justify-between gap-4">
              <p className="shrink-0">Product ID</p>
              <p className="min-w-0 break-words text-right">
                {currentAsset.productId || ''}
              </p>
            </div>
            <div className="flex justify-between gap-4">
              <p className="shrink-0">Site Number</p>
              <p className="min-w-0 break-words text-right">{siteNumber}</p>
            </div>
            <div className="flex justify-between gap-4">
              <p className="shrink-0">Site Name</p>
              <p className="min-w-0 break-words text-right">
                {currentAsset.siteName}
              </p>
            </div>
            <div className="flex justify-between gap-4">
              <p className="shrink-0">Address</p>
              <p className="min-w-0 break-words text-right">
                {[
                  currentAsset.addressLine1,
                  currentAsset.addressLine2,
                  currentAsset.city,
                  currentAsset.state,
                  currentAsset.postalCode,
                ]
                  .filter(Boolean)
                  .join(', ')}
              </p>
            </div>
          </div>
          <Form.Item
            label={<span className="font-semibold">Requester Note</span>}
            htmlFor={noteInputId}
            layout="vertical"
            required
            validateStatus={noteError ? 'error' : undefined}
            help={noteError}
            style={{ margin: 0 }}
          >
            <Input.TextArea
              id={noteInputId}
              rows={4}
              value={requesterNote}
              onChange={(event) => setRequesterNote(event.target.value)}
              aria-required="true"
              aria-invalid={Boolean(noteError)}
              disabled={isSubmitting}
            />
          </Form.Item>
          <div className="flex flex-col gap-2 items-center mt-4">
            <div className="flex justify-end gap-3 w-full">
              <Button
                type="primary"
                disabled={!canSubmit}
                loading={isSubmitting}
                onClick={submit}
              >
                Submit
              </Button>
            </div>
          </div>
        </div>
      )}
    </Drawer>
  );
};

export default AssetEntitlementActionDrawer;
