export const filterMap = new Map([
  ['installedTs', 'Install Date'],
  ['productId', 'ProductID'],
  ['siteName', 'Site Name'],
  ['serialNbr', 'Serial Number'],
  ['serviceTag', 'Service Tag'],
  ['hasServiceTag', 'Service Tag'],
  ['productId', 'Product ID'],
  ['city', 'City'],
  ['entitlement', 'Service Contracts'],
  ['address', 'Address'],
  ['state', 'State'],
  ['customerNbr', 'Customer Nbr'],
  ['ncrSiteId', 'Site Number'],
  ['addressLine2', 'Address Line 2'],
  ['pendingCustomerRequestedUpdate', 'Pending Customer Requested Update'],
]);

export const filterValue = (searchKey: string, searchValue: string) => {
  if (searchKey === 'hasServiceTag') {
    return searchValue === 'true' ? 'Service Tag' : 'Blank, NULL';
    }
  // NEW: chip value shows True / False, same wording as the radio buttons
  if (searchKey === 'pendingCustomerRequestedUpdate') {
        return searchValue === 'true' ? 'True' : 'False';
    }
  return searchValue;
};
