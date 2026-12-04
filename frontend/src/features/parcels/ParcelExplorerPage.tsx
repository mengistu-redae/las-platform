import { useEffect, useRef, useState } from 'react'
import { Badge, Group, Stack, Table, Text, TextInput, Title } from '@mantine/core'
import Map from 'ol/Map'
import View from 'ol/View'
import TileLayer from 'ol/layer/Tile'
import OSM from 'ol/source/OSM'
import TileWMS from 'ol/source/TileWMS'
import { useTranslation } from 'react-i18next'
import { ParcelDossierPanel } from './ParcelDossierPanel'
import { useSearchParcels } from './useParcels'

const GEOSERVER_WMS_URL = '/geoserver/las/wms'

/**
 * Parcel explorer (Section 10 of docs/system-design.md): the GeoServer WMS parcels layer over a
 * generic OSM basemap — no real orthophoto asset exists for this deployment yet [OPEN]. Parcel
 * creation/subdivision/consolidation are API-driven only in this milestone (no drawing tool);
 * this page is read-only: map, search, and the parcel/dossier panel.
 */
export function ParcelExplorerPage() {
  const { t } = useTranslation()
  const mapRef = useRef<HTMLDivElement>(null)
  const [kebele, setKebele] = useState('')
  const [q, setQ] = useState('')
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const { data: parcels, isLoading } = useSearchParcels({ kebele, q })

  useEffect(() => {
    if (!mapRef.current) return
    const map = new Map({
      target: mapRef.current,
      layers: [
        new TileLayer({ source: new OSM() }),
        new TileLayer({
          source: new TileWMS({
            url: GEOSERVER_WMS_URL,
            params: { LAYERS: 'las:parcels_current', TILED: true },
            serverType: 'geoserver',
          }),
        }),
      ],
      view: new View({ center: [0, 0], zoom: 2 }),
    })
    return () => map.setTarget(undefined)
  }, [])

  return (
    <Stack p="md" gap="lg">
      <Title order={2}>{t('parcels.title')}</Title>

      <Group align="flex-start" gap="xl" wrap="nowrap">
        <Stack flex={1}>
          <Group>
            <TextInput
              placeholder={t('parcels.searchPlaceholder')}
              value={q}
              onChange={(e) => setQ(e.currentTarget.value)}
            />
            <TextInput
              placeholder={t('parcels.kebelePlaceholder')}
              value={kebele}
              onChange={(e) => setKebele(e.currentTarget.value)}
              w={120}
            />
          </Group>

          <div ref={mapRef} style={{ width: '100%', height: 420, background: '#e9ecef' }} />

          {isLoading && <Text size="sm">{t('dashboard.loadingProfile')}</Text>}
          {parcels && parcels.length > 0 && (
            <Table highlightOnHover>
              <Table.Thead>
                <Table.Tr>
                  <Table.Th>{t('parcels.localParcelNo')}</Table.Th>
                  <Table.Th>{t('parcels.kebeleCode')}</Table.Th>
                  <Table.Th>{t('parcels.lifecycleStatus')}</Table.Th>
                  <Table.Th>{t('parcels.areaM2')}</Table.Th>
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {parcels.map((parcel) => (
                  <Table.Tr
                    key={parcel.id}
                    onClick={() => setSelectedId(parcel.id)}
                    style={{ cursor: 'pointer' }}
                  >
                    <Table.Td>{parcel.displayAlias ?? parcel.localParcelNo}</Table.Td>
                    <Table.Td>{parcel.kebeleCode}</Table.Td>
                    <Table.Td>
                      <Badge size="sm">{parcel.lifecycleStatus}</Badge>
                    </Table.Td>
                    <Table.Td>{parcel.areaM2.toFixed(2)}</Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          )}
        </Stack>

        {selectedId && (
          <Stack w={320}>
            <ParcelDossierPanel parcelId={selectedId} />
          </Stack>
        )}
      </Group>
    </Stack>
  )
}
