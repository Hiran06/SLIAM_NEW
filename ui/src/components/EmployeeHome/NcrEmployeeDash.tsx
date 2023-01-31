import React, { useEffect } from 'react';

import L from 'leaflet';

import { blueIcon, greenIcon, redIcon } from './PinMarkerIcons';

const NcrEmployeeDash = () => {
  useEffect(() => {
    const currentLat = 40.77536952274712;
    const currentLong = -73.98398113599266;
    const currentZoom = 14;
    const centerLat = currentLat;
    const centerLong = currentLong;
    const centerZoom = currentZoom;
    const map = L.map('map', {
      center: [centerLat, centerLong],
      zoom: centerZoom,
    });
    map.setView(new L.LatLng(centerLat, centerLong), 12);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution:
        '&copy; <a href="https://openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(map);

    const nycLandmarksCoords: number[][] = [
      [40.75821846421344, -73.98559623670853],
      [40.75379964191699, -73.98320040694308],
      [40.748603018963045, -73.98569658156977],
      [40.78316284106926, -73.96583668035815],
      [40.70625669706811, -73.99682112010095],
      [40.70306942831204, -74.01532810912988],
      [40.748171276728954, -74.00482926768872],
      [40.76483490818169, -73.97429290693968],
      [40.73103823153579, -73.99735345296763],
    ];
    const nycRestaurantsCoords: number[][] = [
      [40.76840464710042, -73.98292025189792],
      [40.73343940474369, -73.98768519358978],
      [40.74223597595796, -74.00547723772182],
      [40.74179817670728, -73.98720310885562],
      [40.741245421062494, -73.99144099349857],
      [40.80270949235301, -73.9673820069351],
      [40.72837430704702, -73.98230172436318],
    ];
    const r3Marker = L.marker([40.756861006554374, -73.98344215162975], {
      icon: greenIcon,
    }).addTo(map);
    function onClick(e: { target: { getPopup: () => any } }) {
      const popup = e.target.getPopup();
      const content = popup.getContent();

      console.log(content);
    }
    r3Marker.bindPopup('R3 NYC');
    r3Marker.on('click', onClick);
    const nycLandmarksNames: string[] = [
      'Times Square',
      'Bryant Park',
      'Empire State Building',
      'Central Park',
      'Brooklyn Bridge',
      'Battery Park',
      'The High Line',
      'The Plaza',
      'Washington Square Park',
    ];
    const nycRestaurantsNames: string[] = [
      'Per Se',
      "Joe's Pizza",
      'Very Fresh Noodles',
      'Eleven Madison',
      'Cote',
      'Absolute Bagels',
      'Tompkins Square Bagels',
    ];
    for (let i = 0; i < nycLandmarksCoords.length; i += 1) {
      const m1 = L.marker(
        [nycLandmarksCoords[i][0], nycLandmarksCoords[i][1]],
        {
          icon: blueIcon,
        }
      ).addTo(map);
      m1.bindPopup(nycLandmarksNames[i]);
      m1.on('click', onClick);
    }
    for (let i = 0; i < nycRestaurantsCoords.length; i += 1) {
      const m2 = L.marker(
        [nycRestaurantsCoords[i][0], nycRestaurantsCoords[i][1]],
        {
          icon: redIcon,
        }
      ).addTo(map);
      m2.bindPopup(nycRestaurantsNames[i]);
      m2.on('click', onClick);
    }
  });
  return <div id="map" style={{ width: '800px', height: '600px' }} />;
};

export default NcrEmployeeDash;
