import React from 'react';

import { LatLngTuple } from 'leaflet';

import { samplePinDataObj } from '../../../models/PinDataType';

export type Contract = {
  id: string;
  contractNbr: string;
  customerId: string;
  category: string;
  customer: string;
  assetCount: number;
  ncrId: string;
  status: string;
  startDate: string;
  endDate: string;
  createdAt: string;
  updatedAt: string;
  isActive: boolean;
};

export const contract1: Contract = {
  id: '123456',
  contractNbr: '1234-5678-9101',
  customerId: '12345678',
  category: 'Contract',
  customer: 'Bank of America',
  assetCount: 7,
  ncrId: '9876-5432-1010',
  status: 'Approved',
  startDate: '2022-01-01',
  endDate: '2024-01-01',
  createdAt: '2021-12-01',
  updatedAt: '2023-02-13',
  isActive: true,
};

export const contract1AssetLocations1: samplePinDataObj[] = [
  {
    address: '165 E Broadway, New York, NY 10002',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.71400065382827, -73.98988595909194],
  },
  {
    address: '38 Pitt St, New York, NY 10002',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7191121215421, -73.9820191941885],
  },
  {
    address: '245 E 10th St, New York, NY 10009',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7285069793247, -73.9838192603131],
  },
  {
    address: '771 Broadway, New York, NY 10003',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.731611213704, -73.9915352108115],
  },
  {
    address: '9 W 46th St, New York, NY 10036',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7565595663465, -73.9795967460771],
  },
  {
    address: '410 W 48th St, New York, NY 10036',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7622592130662, -73.9907657702498],
  },
  {
    address: '811 7th Ave, New York, NY 10019',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7622723316119, -73.9815215215743],
  },
  {
    address: '241 W 57th St, New York, NY 10019',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.76697565853963, -73.98245919917527],
  },
  {
    address: '1890 Broadway, New York, NY 10023',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.771219610136995, -73.98183611499518],
  },
  {
    address: '140 W 60th St, New York, NY 10023',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7703885939374, -73.9862545657374],
  },
];

export const contract1AssetLocations: LatLngTuple[] = [
  [40.7144073257501, -73.9897572318175],
  [40.7191121215421, -73.9820191941885],
  [40.7285069793247, -73.9838192603131],
  [40.731611213704, -73.9915352108115],
  [40.7565595663465, -73.9795967460771],
  [40.7622592130662, -73.9907657702498],
  [40.7622723316119, -73.9815215215743],
  [40.7675526031791, -73.9802275892386],
  [40.7703745793221, -73.97996926693],
  [40.7703885939374, -73.9862545657374],
];
