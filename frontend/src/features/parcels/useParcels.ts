import { useQuery } from '@tanstack/react-query'
import { apiFetch } from '../../shared/api/apiFetch'

export interface GeoJsonGeometry {
  type: string
  coordinates: unknown
}

export interface Parcel {
  id: string
  nationalParcelId: string | null
  localParcelNo: string
  displayAlias: string | null
  legacyParcelNos: string[]
  kebeleCode: string
  geometry: GeoJsonGeometry
  areaM2: number
  accuracyClass: string
  surveySourceId: string | null
  surveyorId: string | null
  surveyDate: string | null
  landUse: string | null
  lifecycleStatus: string
  origin: string
  version: number
}

export interface LineageStep {
  parentId: string
  childId: string
  lineageType: string
  transactionId: string
  createdAt: string
}

export interface ParcelDossier {
  current: Parcel
  previousBoundaries: Parcel[]
  lineage: LineageStep[]
}

async function fetchJson<T>(input: RequestInfo): Promise<T> {
  const response = await apiFetch(input)
  if (!response.ok) {
    throw new Error(`Request failed: ${response.status}`)
  }
  return response.json()
}

export interface ParcelSearchParams {
  kebele?: string
  q?: string
}

export function useSearchParcels(params: ParcelSearchParams) {
  const qs = new URLSearchParams()
  if (params.kebele) qs.set('kebele', params.kebele)
  if (params.q) qs.set('q', params.q)
  const enabled = Boolean(params.kebele?.trim() || params.q?.trim())
  return useQuery({
    queryKey: ['parcels', 'search', params],
    queryFn: () => fetchJson<Parcel[]>(`/api/v1/parcels?${qs.toString()}`),
    enabled,
  })
}

export function useParcelDossier(parcelId: string | null) {
  return useQuery({
    queryKey: ['parcels', parcelId, 'dossier'],
    queryFn: () => fetchJson<ParcelDossier>(`/api/v1/parcels/${parcelId}/dossier`),
    enabled: parcelId !== null,
  })
}
