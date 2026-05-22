import { useState } from 'react';
import { Map, Marker, ZoomControl } from 'pigeon-maps';
import { useNavigate } from 'react-router-dom';

import { blueIconUrl, greenIconUrl, redIconUrl } from './PinMarkerIcons';
import { useClient } from '../../Context/ClientContextProvider';
import { AssetType } from '../../models/AssetType';
import { samplePinDataObj, LatLngCoords } from '../../models/PinDataType';
import './AssetMap.scss';

type Props = {
  redData?: AssetType[];
  blueData?: any;
  greenData?: AssetType[];
  siteData?: any[];
  height: number;
  currentSite?: any;
};

type MarkerData = {
  pinData: samplePinDataObj;
  iconUrl: string;
  title: string;
  popupContent: string;
  navigateTo: string;
};

const AssetMap = ({
  redData = [],
  greenData = [],
  blueData = [],
  siteData = [],
  height,
  currentSite,
}: Props) => {
  const navigate = useNavigate();
  const { singleClient } = useClient();
  const { pathname: origLocation } = window.location;
  const customerID = singleClient?.id;
  const [activeMarkerIndex, setActiveMarkerIndex] = useState<number | null>(
    null
  );

  const convertGeotagData = (
    geotagPoint: string[] = ['0', '0']
  ): LatLngCoords => {
    return [
      Number(geotagPoint[0] ? geotagPoint[0] : '0'),
      Number(geotagPoint[1] ? geotagPoint[1] : '0'),
    ];
  };

  const convertToPinObject = (sites: any) => {
    const newAssetsList: samplePinDataObj[] = [];
    const assetsList: any[] = sites!;
    for (let i = 0; i < assetsList?.length; i += 1) {
      if (currentSite?.site?.ncrSiteId !== assetsList[i]?.site?.ncrSiteId) {
        newAssetsList.push({
          address: ''.concat(
            assetsList[i]?.site?.addressLine1!,
            ', ',
            assetsList[i]?.site?.city!,
            ', ',
            assetsList[i]?.site?.state!,
            ' ',
            assetsList[i]?.site?.postalCode!,
            ', ',
            assetsList[i]?.site?.country!
          ),

          id: assetsList[i]?.id!,
          coords: convertGeotagData(
            assetsList[i]?.site?.geotag
              ? assetsList[i]?.site?.geotag
              : ['0', '0']
          ),
          siteId: assetsList[i]?.site?.ncrSiteId!,
        });
        if (i === assetsList.length - 1) {
          newAssetsList.push({
            address: ''.concat(
              assetsList[i]?.previousSite?.addressLine1!,
              ', ',
              assetsList[i]?.previousSite?.city!,
              ', ',
              assetsList[i]?.previousSite?.state!,
              ' ',
              assetsList[i]?.previousSite?.postalCode!,
              ', ',
              assetsList[i]?.previousSite?.country!
            ),

            id: assetsList[i]?.previousSite?.id!,
            coords: convertGeotagData(
              assetsList[i]?.previousSite?.geotag
                ? assetsList[i]?.previousSite?.geotag
                : ['0', '0']
            ),
            siteId: assetsList[i]?.site?.ncrSiteId!,
          });
        }
      }
    }
    return newAssetsList;
  };

  const convertToPinObjectRed = (sites: any) => {
    const newAssetsList: samplePinDataObj[] = [];
    const assetsList: AssetType[] = sites!;

    for (let i = 0; i < assetsList?.length; i += 1) {
      newAssetsList.push({
        address: ''.concat(
          assetsList[i]?.site?.addressLine1!,
          ', ',
          assetsList[i]?.site?.city!,
          ', ',
          assetsList[i]?.site?.state!,
          ' ',
          assetsList[i]?.site?.postalCode!,
          ', ',
          assetsList[i]?.site?.country!
        ),
        id: assetsList[i]?.id!,
        coords: convertGeotagData(
          assetsList[i]?.site?.geotag ? assetsList[i]?.site?.geotag : ['0', '0']
        ),
        siteId: assetsList[i]?.site?.ncrSiteId!,
      });
      if (assetsList[i]?.locationMismatched === true) {
        newAssetsList.push({
          address: ''.concat(
            assetsList[i]?.site?.addressLine1!,
            ', ',
            assetsList[i]?.site?.city!,
            ', ',
            assetsList[i]?.site?.state!,
            ' ',
            assetsList[i]?.site?.postalCode!,
            ', ',
            assetsList[i]?.site?.country!
          ),

          id: assetsList[i]?.id!,
          coords: [
            Number(assetsList[i]?.scanLatitude!),
            Number(assetsList[i]?.scanLongitude!),
          ],
          siteId: assetsList[i]?.site?.ncrSiteId!,
        });
      }
    }
    return newAssetsList;
  };

  const convertSiteToPinObject = (sites: any[]) => {
    const newSitesList: samplePinDataObj[] = [];
    const sitesList: any[] = sites!;
    for (let i = 0; i < sitesList?.length; i += 1) {
      newSitesList.push({
        address: ''.concat(
          sitesList[i]?.addressLine1,
          ', ',
          sitesList[i]?.city,
          ', ',
          sitesList[i]?.state,
          ' ',
          sitesList[i]?.postalCode,
          ', ',
          sitesList[i]?.country
        ),
        id: sitesList[i]?.id,
        coords: convertGeotagData(
          sitesList[i]?.geotag ? sitesList[i]?.geotag : ['0', '0']
        ),
        siteId: sitesList[i]?.ncrSiteId!,
      });
    }
    return newSitesList;
  };

  const redDataPinObj = convertToPinObjectRed(redData);
  const blueDataPinObj = convertToPinObject(blueData);
  const greenDataPinObj = convertToPinObject(greenData);
  const siteDataPinObj = convertSiteToPinObject(siteData);

  const allPins = redDataPinObj.concat(
    blueDataPinObj,
    greenDataPinObj,
    siteDataPinObj
  );

  const dataCenter = (data: samplePinDataObj[]): LatLngCoords => {
    if (data.length !== 0) {
      let sLat = 0;
      let sLong = 0;
      for (let i = 0; i < data.length; i += 1) {
        sLat += data[i].coords[0];
        sLong += data[i].coords[1];
      }
      return [sLat / data.length, sLong / data.length];
    }
    return [37.0902, -95.7129];
  };

  const dataZoom = (data: samplePinDataObj[]) => {
    if (data.length === 0) return 4;
    if (data.length === 1) return 18;

    const lats: number[] = [];
    const longs: number[] = [];
    for (let i = 0; i < data.length; i += 1) {
      lats.push(data[i].coords[0]);
      longs.push(data[i].coords[1]);
    }
    const absDiffLat = Math.abs(Math.max(...lats) - Math.min(...lats));
    const absDiffLong = Math.abs(Math.max(...longs) - Math.min(...longs));

    if (absDiffLat === 0 && absDiffLong === 0) return 18;

    const zoomLat = absDiffLat > 0 ? Math.log2(360 / absDiffLat) : 20;
    const zoomLong = absDiffLong > 0 ? Math.log2(720 / absDiffLong) : 20;
    const calculatedZoom = Math.min(zoomLat, zoomLong);

    return Math.max(1, Math.min(18, Math.floor(calculatedZoom)));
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

  const getRedTitle = (index: number) => {
    if (redData[index]?.site?.siteStatus === 'UnVerified') {
      return 'UNVERIFIED ADDRESS '.concat(
        'Site Id: ',
        redDataPinObj[index].siteId!,
        '\n',
        ' Address: ',
        redDataPinObj[index].address!
      );
    }
    if (redData[index]?.locationMismatched === true) {
      return 'LOCATION MISMATCH '.concat(
        'Site Id: ',
        redDataPinObj[index].siteId!,
        '\n',
        ' Logged Address: ',
        redDataPinObj[index].address!,
        ' Logged Location: ',
        redDataPinObj[index].coords!.toString()
      );
    }
    return 'LOCATION MISMATCH '.concat(
      'Site Id: ',
      redDataPinObj[index].siteId!,
      '\n',
      '; Current Location: ',
      redDataPinObj[index].coords!.toString()
    );
  };

  const getRedPopup = (index: number) => {
    if (redData[index]?.site?.siteStatus === 'UnVerified') {
      return 'UNVERIFIED ADDRESS '.concat(
        'Site Id: ',
        redDataPinObj[index].siteId!,
        '\n',
        ' Address: ',
        redDataPinObj[index].address!
      );
    }
    if (redData[index]?.locationMismatched === true) {
      return 'LOCATION MISMATCH '.concat(
        'Site Id: ',
        redDataPinObj[index].siteId!,
        '\n',
        ' Logged Address: ',
        redDataPinObj[index].address!,
        ' Logged Location: ',
        redDataPinObj[index].coords!.toString()
      );
    }
    return ''.concat(
      'Site Id: ',
      redDataPinObj[index].siteId!,
      '\n',
      '; Current Location: ',
      redDataPinObj[index].coords!.toString()
    );
  };

  const getSiteTitle = (index: number) => {
    if (siteData[index]?.siteStatus === 'Verified') {
      return 'Site Id.: '.concat(
        siteDataPinObj[index].siteId!,
        '\n',
        'Address: ',
        siteDataPinObj[index].address!
      );
    }
    if (siteData[index]?.locationMismatched === true) {
      return 'LOCATION MISMATCH '.concat(
        'Site Id: ',
        siteDataPinObj[index].siteId!,
        '\n',
        ' Logged Address: ',
        siteDataPinObj[index].address!,
        '; Current Location: ',
        siteDataPinObj[index].coords!.toString()
      );
    }
    return 'UNVERIFIED ADDRESS '.concat(
      'Site Id: ',
      siteDataPinObj[index].siteId!,
      '\n',
      ' Address: ',
      siteDataPinObj[index].address!
    );
  };

  const markers: MarkerData[] = [
    ...redDataPinObj.map((pin, index) => ({
      pinData: pin,
      iconUrl: redIconUrl,
      title: getRedTitle(index),
      popupContent: getRedPopup(index),
      navigateTo: getPath().concat('/assets/', redDataPinObj[index].id!),
    })),
    ...greenDataPinObj.map((pin) => ({
      pinData: pin,
      iconUrl: greenIconUrl,
      title: 'Site Id: '.concat(pin.siteId!, '\n', 'Address: ', pin.address!),
      popupContent: 'Site Id: '.concat(
        pin.siteId!,
        '\n',
        'Address: ',
        pin.address!
      ),
      navigateTo: getPath().concat('/assets/', pin.id!),
    })),
    ...blueDataPinObj.map((pin) => ({
      pinData: pin,
      iconUrl: blueIconUrl,
      title: 'Site Id: '.concat(pin.siteId!, '\n', 'Address: ', pin.address!),
      popupContent: 'Site Id: '.concat(
        pin.siteId!,
        '\n',
        '\nAddress: ',
        pin.address!
      ),
      navigateTo: getPath().concat('/assets/', pin.id!),
    })),
    ...siteDataPinObj.map((pin, index) => ({
      pinData: pin,
      iconUrl:
        siteData[index]?.siteStatus === 'Verified' ? greenIconUrl : redIconUrl,
      title: getSiteTitle(index),
      popupContent: getSiteTitle(index),
      navigateTo: getPath().concat('/sites/', siteData[index]?.id ?? ''),
    })),
  ];

  if (currentSite?.locationVerificationStatus === 'Verified') {
    const currentSiteCoords: LatLngCoords = [
      Number(currentSite?.site?.geotag?.[0] ?? 0),
      Number(currentSite?.site?.geotag?.[1] ?? 0),
    ];
    const currentTitle = 'Site Id.: '.concat(
      currentSite?.site?.ncrSiteId!,
      '\n',
      'Address: ',
      currentSite?.site?.address!
    );
    let currentPopup: string;
    if (currentSite?.site?.siteStatus === 'Verified') {
      currentPopup = 'Site Id.: '.concat(
        currentSite?.site?.siteId!,
        '\n',
        'Address: ',
        currentSite?.site?.address!
      );
    } else if (currentSite?.site?.locationMismatched === true) {
      currentPopup = 'LOCATION MISMATCH '.concat(
        'Site Id: ',
        currentSite?.site?.siteId!,
        '\n',
        ' Logged Address: ',
        currentSite?.site?.address!,
        '; Current Location: ',
        currentSiteCoords.toString()
      );
    } else {
      currentPopup = 'UNVERIFIED ADDRESS '.concat(
        'Site Id: ',
        currentSite?.site?.siteId!,
        '\n',
        ' Address: ',
        currentSite?.site?.address!
      );
    }
    markers.push({
      pinData: {
        address: currentSite?.site?.address!,
        siteId: currentSite?.site?.ncrSiteId!,
        id: currentSite?.site?.id!,
        coords: currentSiteCoords,
      },
      iconUrl: greenIconUrl,
      title: currentTitle,
      popupContent: currentPopup,
      navigateTo: getPath().concat('/sites/', currentSite?.site?.id!),
    });
  }

  const center = dataCenter(allPins);
  const zoom = dataZoom(allPins);

  return (
    <div className="asset-map">
      {allPins.length === 0 && (
        <div className="no-map-data-container">
          <div className="no-map-data">
            <h1>No Asset Data</h1>
          </div>
        </div>
      )}
      <Map center={center} zoom={zoom} height={height}>
        <ZoomControl />
        {markers.map((marker, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`marker-${index}`}
            anchor={marker.pinData.coords}
            width={50}
            color="#e74c3c"
            onMouseOver={() => setActiveMarkerIndex(index)}
            onMouseOut={() => setActiveMarkerIndex(null)}
            onClick={() => navigate(marker.navigateTo)}
          />
        ))}
      </Map>
      {activeMarkerIndex !== null && markers[activeMarkerIndex] && (
        <div
          style={{
            position: 'absolute',
            top: 10,
            right: 10,
            background: 'white',
            padding: '10px 14px',
            borderRadius: 6,
            boxShadow: '0 2px 8px rgba(0,0,0,0.3)',
            whiteSpace: 'pre-line',
            minWidth: 180,
            maxWidth: 300,
            zIndex: 1000,
            pointerEvents: 'none',
          }}
        >
          {markers[activeMarkerIndex].popupContent}
        </div>
      )}
    </div>
  );
};

export default AssetMap;
