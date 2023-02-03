import React, { useEffect } from 'react';

import L, { LatLngExpression } from 'leaflet';
import { MapContainer, TileLayer, Marker, Popup } from 'react-leaflet';

import 'leaflet/dist/leaflet.css';
import { blueIcon, greenIcon, redIcon } from './PinMarkerIcons';

const icon = new L.Icon({
  iconUrl: './marker.png',
  iconSize: new L.Point(25, 41),
  iconAnchor: [13, 41],
});

const AssetMap = () => {
  const centerLat = 40.77536952274712;
  const centerLong = -73.98398113599266;
  const centerZoom = 11;
  const location: LatLngExpression = [centerLat, centerLong];
  const r3Marker: LatLngExpression = [40.756861006554374, -73.98344215162975];

  const nycLandmarksCoords: LatLngExpression[] = [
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

  return (
    <>
      <MapContainer
        center={location}
        zoom={centerZoom}
        style={{ width: '100%', height: 500 }}
      >
        <TileLayer url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        <Marker position={r3Marker} icon={greenIcon} />
        {nycLandmarksCoords.map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={blueIcon}
            title={nycLandmarksNames[index]}
          >
            <Popup>{nycLandmarksNames[index]}</Popup>
          </Marker>
        ))}
      </MapContainer>
    </>
  );
};

export default AssetMap;
