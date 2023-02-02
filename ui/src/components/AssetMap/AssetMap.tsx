import React, { useEffect } from 'react';

import L from 'leaflet';

import { redIcon } from './PinMarkerIcons';
import { sampleRedData } from './SampleData';

const AssetMap = () => {
  function dataCenter() {
    let sLat = 0;
    let sLong = 0;
    for (let i = 0; i < sampleRedData.length; i += 1) {
      sLat += sampleRedData[i][0];
      sLong += sampleRedData[i][1];
    }
    const cLat = sLat / sampleRedData.length;
    const cLong = sLong / sampleRedData.length;
    return [cLat, cLong];
  }
  function dataZoom() {
    const lats: number[] = [];
    const longs: number[] = [];
    for (let i = 0; i < sampleRedData.length; i += 1) {
      lats.push(sampleRedData[i][0]);
      longs.push(sampleRedData[i][1]);
    }
    const absDiffLat = Math.abs(Math.max(...lats) - Math.min(...lats));
    const absDiffLong = Math.abs(Math.max(...longs) - Math.min(...longs));
    const zoomLat = Math.log2(360 / absDiffLat);
    const zoomLong = Math.log2(720 / absDiffLong);

    return Math.min(zoomLat, zoomLong);
  }
  function mapStuff() {
    const centerLat = dataCenter()[0];
    const centerLong = dataCenter()[1];
    const centerZoom = dataZoom();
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
    for (let i = 0; i < sampleRedData.length; i += 1) {
      const m = L.marker([sampleRedData[i][0], sampleRedData[i][1]], {
        icon: redIcon,
      }).addTo(map);
      m.bindPopup(
        sampleRedData[i][0]
          .toString()
          .concat(',', sampleRedData[i][1].toString())
      );
      m.on('click', onClick);
    }
  }
  useEffect(() => {
    try {
      mapStuff();
    } catch (e) {
      window.location.reload();
    }
  });
  return <div id="map" style={{ width: '600px', height: '500px' }} />;
};

export {};
export default AssetMap;
