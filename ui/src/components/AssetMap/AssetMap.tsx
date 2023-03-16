import React, { useCallback, useEffect, useState } from 'react';

import L, { LatLngExpression, LatLngLiteral, LatLngTuple } from 'leaflet';
import { MapContainer, TileLayer, Marker, Popup, useMap } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';
import { useLocation, useNavigate } from 'react-router-dom';

import { blueIcon, greenIcon, redIcon } from './PinMarkerIcons';
import { samplePinDataObj } from './SampleData';

type Props = {
  redData?: samplePinDataObj[];
  blueData?: samplePinDataObj[];
  greenData?: samplePinDataObj[];
  siteData?: samplePinDataObj[];
  height: number;
};

const AssetMap: React.FC<Props> = ({
  redData = [],
  greenData = [],
  blueData = [],
  siteData = [],
  height,
}) => {
  const navigate = useNavigate();
  const origLocation = useLocation().pathname;
  const customerID = window.location.pathname.split('/').slice(3)[0];

  const dataCenter = (data: samplePinDataObj[]) => {
    let sLat = 0;
    let sLong = 0;
    for (let i = 0; i < data.length; i += 1) {
      sLat += data[i].coords[0];
      sLong += data[i].coords[1];
    }
    const cLat = sLat / data.length;
    const cLong = sLong / data.length;
    const coords: LatLngTuple = [cLat, cLong];
    return coords;
  };
  const dataZoom = (data: samplePinDataObj[]) => {
    const lats: number[] = [];
    const longs: number[] = [];
    for (let i = 0; i < data.length; i += 1) {
      lats.push(data[i].coords[0]);
      longs.push(data[i].coords[1]);
    }
    const absDiffLat = Math.abs(Math.max(...lats) - Math.min(...lats));
    const absDiffLong = Math.abs(Math.max(...longs) - Math.min(...longs));
    const zoomLat = Math.log2(360 / absDiffLat);
    const zoomLong = Math.log2(720 / absDiffLong);

    return Math.min(zoomLat, zoomLong);
  };
  const ChangeView = () => {
    const map = useMap();
    map.setView(
      dataCenter(redData?.concat(blueData, greenData, siteData)),
      dataZoom(redData?.concat(blueData, greenData, siteData))
    );
    return null;
  };
  const getCoords = (data: samplePinDataObj[]) => {
    const latlon: LatLngTuple[] = [];
    for (let i = 0; i < data.length; i += 1) {
      latlon.push(data[i].coords);
    }
    return latlon;
  };

  const getPath = () => {
    let location = origLocation;

    if (location.includes('/dashboard')) {
      location = '/dashboard';
    } else if (location.includes('/customers')) {
      location = `/ncr/customers/${customerID}`;
    } else {
      location = '/ncr';
    }
    return location;
  };

  return (
    <>
      <MapContainer
        center={dataCenter(redData?.concat(blueData, greenData, siteData))}
        zoom={dataZoom(redData?.concat(blueData, greenData, siteData))}
        style={{ width: '100%', height }}
      >
        <ChangeView />
        <TileLayer url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        {getCoords(redData).map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={redIcon}
            title={'Serial: '.concat(
              redData[index].serial,
              '\n',
              'Address: ',
              redData[index].address
            )}
            eventHandlers={{
              click: (e) => {
                navigate(getPath().concat('/assets/', redData[index].serial));
              },
              mouseover: (e) => {
                e.target.openPopup();
              },
              mouseout: (e) => {
                e.target.closePopup();
              },
            }}
          >
            <Popup>
              {'Serial: '.concat(
                redData[index].serial,
                '\n',
                '\nAddress: ',
                redData[index].address
              )}
            </Popup>
          </Marker>
        ))}
        {getCoords(greenData).map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={greenIcon}
            title={'Serial: '.concat(
              greenData[index].serial,
              '\n',
              'Address: ',
              greenData[index].address
            )}
            eventHandlers={{
              click: (e) => {
                navigate(getPath().concat('/assets/', greenData[index].serial));
              },
              mouseover: (e) => {
                e.target.openPopup();
              },
              mouseout: (e) => {
                e.target.closePopup();
              },
            }}
          >
            <Popup>
              {'Serial: '.concat(
                greenData[index].serial,
                '\n',
                'Address: ',
                greenData[index].address
              )}
            </Popup>
          </Marker>
        ))}
        {getCoords(blueData).map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={blueIcon}
            title={'Serial: '.concat(
              blueData[index].serial,
              '\n',
              'Address: ',
              blueData[index].address
            )}
            eventHandlers={{
              click: (e) => {
                navigate(getPath().concat('/assets/', blueData[index].serial));
              },
              mouseover: (e) => {
                e.target.openPopup();
              },
              mouseout: (e) => {
                e.target.closePopup();
              },
            }}
          >
            <Popup>
              {'Serial: '.concat(
                blueData[index].serial,
                '\n',
                '\nAddress: ',
                blueData[index].address
              )}
            </Popup>
          </Marker>
        ))}
        {getCoords(siteData).map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={redIcon}
            title={'Site No.: '.concat(
              siteData[index].serial,
              '\n',
              'Address: ',
              siteData[index].address
            )}
            eventHandlers={{
              click: (e) => {
                navigate(getPath().concat('/sites/', siteData[index].serial));
              },
              mouseover: (e) => {
                e.target.openPopup();
              },
              mouseout: (e) => {
                e.target.closePopup();
              },
            }}
          >
            <Popup>
              {'Site No.: '.concat(
                siteData[index].serial,
                '\n',
                '\nAddress: ',
                siteData[index].address
              )}
            </Popup>
          </Marker>
        ))}
      </MapContainer>
    </>
  );
};

export default AssetMap;
