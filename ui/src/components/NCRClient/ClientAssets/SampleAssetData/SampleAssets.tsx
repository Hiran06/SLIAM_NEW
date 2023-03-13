import React from 'react';

import { LatLngTuple } from 'leaflet';

import { samplePinDataObj } from '../../../../models/PinDataType';

export type Asset = {
  id: number;
  itemInstance: string;
  manufacturer: string;
  productId: string;
  serialNumber: string;
  softwareKeyId: string;
  owner: string;
  retired: string;
  contractId: string;
  status: string;
  createdAt: string;
  updatedAt: string;
  active: boolean;
};

export type AssetMoveHistory = {
  currentCity: string;
  currentLocation?: samplePinDataObj[];
  reconLocations?: samplePinDataObj[];
  pastLocations?: samplePinDataObj[];
};

export const asset1: Asset = {
  id: 1,
  itemInstance: '000001',
  manufacturer: 'NCR',
  productId: '1234-5678-9101',
  serialNumber: 'NYC-12345678',
  softwareKeyId: '123456',
  owner: 'NCR',
  retired: 'False',
  contractId: '9876-5432-1111',
  status: 'pending approval',
  createdAt: '2020-01-01',
  updatedAt: '2023-02-01',
  active: true,
};

export const asset1MoveHistory: AssetMoveHistory = {
  currentCity: 'New York, NY',
  currentLocation: [
    {
      address: '165 E Broadway, New York, NY 10002',
      serial: asset1.serialNumber,
      locationStatus: 'curr',
      coords: [40.71406571284951, -73.98999324509009],
    },
  ],
  reconLocations: [
    {
      address: '38 Pitt St, New York, NY 10002',
      serial: asset1.serialNumber,
      locationStatus: 'recon',
      coords: [40.7191121215421, -73.9820191941885],
    },
    {
      address: '245 E 10th St, New York, NY 10009',
      serial: asset1.serialNumber,
      locationStatus: 'recon',
      coords: [40.7285069793247, -73.9838192603131],
    },
  ],
  pastLocations: [
    {
      address: '771 Broadway, New York, NY 10003',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.731611213704, -73.9915352108115],
      moveDate: '2021-01-01',
    },
    {
      address: '9 W 46th St, New York, NY 10036',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.7565595663465, -73.9795967460771],
      moveDate: '2021-04-01',
    },
    {
      address: '410 W 48th St, New York, NY 10036',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.7622592130662, -73.9907657702498],
      moveDate: '2021-04-30',
    },
    {
      address: '811 7th Ave, New York, NY 10019',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.7622723316119, -73.9815215215743],
      moveDate: '2022-01-01',
    },
    {
      address: '10 Columbus Circle, Suite SC1010, New York, NY 10019',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.7690964524787, -73.98258794966806],
      moveDate: '2022-03-31',
    },
    {
      address: '33 Central Park West, New York, NY 10023',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.770992085441115, -73.98017312994155],
      moveDate: '2022-10-31',
    },
    {
      address: '140 W 60th St, New York, NY 10023',
      serial: asset1.serialNumber,
      locationStatus: 'past',
      coords: [40.7703885939374, -73.9862545657374],
      moveDate: '2022-12-31',
    },
  ],
};

export const asset2: Asset = {
  id: 2,
  itemInstance: '000002',
  manufacturer: 'NCR',
  productId: '9876-5432-1111',
  serialNumber: 'NYC-87654321',
  softwareKeyId: '123456',
  owner: 'NCR',
  retired: 'False',
  contractId: '1234-5678-9101',
  status: 'pending approval',
  createdAt: '2022-01-01',
  updatedAt: '2023-02-08',
  active: true,
};

export const asset2MoveHistory: AssetMoveHistory = {
  currentCity: 'New York, NY',
  currentLocation: [
    {
      address: '152 E 22nd St, New York, NY 10010',
      serial: asset2.serialNumber,
      locationStatus: 'curr',
      coords: [40.7381753818673, -73.9844106613691],
    },
  ],
  reconLocations: [
    {
      address: '29 3rd Ave, New York, NY 10003',
      serial: asset2.serialNumber,
      locationStatus: 'recon',
      coords: [40.7296371877748, -73.9893597123307],
    },
    {
      address: '200 W 36th St., New York, NY 10018',
      serial: asset2.serialNumber,
      locationStatus: 'recon',
      coords: [40.7526149447711, -73.9903233352775],
    },
  ],
  pastLocations: [
    {
      address: '466 Grand St, New York, NY 10002',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.71553356178547, -73.98378344995048],
      moveDate: '2019-03-28',
    },
    {
      address: '107 Suffolk St, New York, NY 10002',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7192775513285, -73.9862027082362],
      moveDate: '2019-10-31',
    },
    {
      address: '62 Avenue B, New York, NY 10009',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7237300729641, -73.9825064510883],
      moveDate: '2020-01-01',
    },
    {
      address: '315 E 5th St, New York, NY 10003',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7267427832162, -73.9882498330531],
      moveDate: '2020-03-13',
    },
    {
      address: '325 E 6th St, New York, NY 10003',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7269323741899, -73.9872479663398],
      moveDate: '2020-09-19',
    },
    {
      address: '4 Irving Pl, New York, NY 10003',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7340660746127, -73.9880318222707],
      moveDate: '2021-04-01',
    },
    {
      address: '207 E 21st St, New York, NY 10010',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7372791691171, -73.9832749890847],
      moveDate: '2021-05-01',
    },
    {
      address: '1155 Broadway, New York, NY 10001',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7445370078716, -73.9890862568397],
      moveDate: '2021-08-15',
    },
    {
      address: '156 E 33rd St, New York, NY 10016',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7452098211019, -73.9794360834835],
      moveDate: '2021-12-25',
    },
    {
      address: '485 5th Ave, New York, NY 10017',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7526798279338, -73.9808734453251],
      moveDate: '2022-06-01',
    },
    {
      address: '1150 6th Ave, New York, NY 10036',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7561988384998, -73.9825673864844],
      moveDate: '2022-10-01',
    },
    {
      address: '145 W 46th St, New York, NY 10036',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7582506476682, -73.9836651445365],
      moveDate: '2022-10-21',
    },
    {
      address: '309 W 49th St, New York, NY 10019',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7620810127925, -73.987015674992],
      moveDate: '2022-11-01',
    },
    {
      address: '306 W 51st St, New York, NY 10036',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7639084285532, -73.9884779797195],
      moveDate: '2022-11-15',
    },
    {
      address: '217 W 57th St, New York, NY 10019',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7661535188249, -73.9809761083237],
      moveDate: '2023-01-01',
    },
    {
      address: '505 W 57th St, New York, NY 10019',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7696222273711, -73.9887576313695],
      moveDate: '2023-02-01',
    },
    {
      address: '41 Central Park West, New York, NY 10023',
      serial: asset2.serialNumber,
      locationStatus: 'past',
      coords: [40.7714794893527, -73.9800192423814],
      moveDate: '2023-03-01',
    },
  ],
};

export const assetsList: Asset[] = [asset1, asset2];
export const assetMoveList: AssetMoveHistory[] = [
  asset1MoveHistory,
  asset2MoveHistory,
];
