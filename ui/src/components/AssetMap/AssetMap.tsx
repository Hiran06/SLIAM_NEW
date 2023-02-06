import React, { useEffect } from 'react';

import L from 'leaflet';

import { redIcon } from './PinMarkerIcons';
import {
  samplePartsReplacementData,
  sampleRedData,
  sampleSoftwareUpdateData,
  sampleUSAData,
} from './SampleData';

type Props = {
  redData: number[][];
};

const AssetMap: React.FunctionComponent<Props> = ({ redData }) => {
  function dataCenter(data: number[][]) {
    let sLat = 0;
    let sLong = 0;
    for (let i = 0; i < data.length; i += 1) {
      sLat += data[i][0];
      sLong += data[i][1];
    }
    const cLat = sLat / data.length;
    const cLong = sLong / data.length;
    return [cLat, cLong];
  }
  function dataZoom(data: number[][]) {
    const lats: number[] = [];
    const longs: number[] = [];
    for (let i = 0; i < data.length; i += 1) {
      lats.push(data[i][0]);
      longs.push(data[i][1]);
    }
    const absDiffLat = Math.abs(Math.max(...lats) - Math.min(...lats));
    const absDiffLong = Math.abs(Math.max(...longs) - Math.min(...longs));
    const zoomLat = Math.log2(360 / absDiffLat);
    const zoomLong = Math.log2(720 / absDiffLong);

    return Math.min(zoomLat, zoomLong);
  }
  function mapStuff(data: number[][]) {
    const centerLat = dataCenter(data)[0];
    const centerLong = dataCenter(data)[1];
    const centerZoom = dataZoom(data);
    const map = L.map('map', {
      center: [centerLat, centerLong],
      zoom: centerZoom,
    });
    map.invalidateSize();
    map.setView(new L.LatLng(centerLat, centerLong), centerZoom);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution:
        '&copy; <a href="https://openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(map);

    function onClick(e: { target: { getPopup: () => any } }) {
      e.target.getPopup();
    }
    for (let i = 0; i < data.length; i += 1) {
      const m = L.marker([data[i][0], data[i][1]], {
        icon: redIcon,
      }).addTo(map);
      m.bindPopup(data[i][0].toString().concat(',', data[i][1].toString()));
      m.on('click', onClick);
    }
  }
  useEffect(() => {
    mapStuff(redData);
  });
  return <div id="map" style={{ width: '600px', height: '500px' }} />;
};

export {};
export default AssetMap;
