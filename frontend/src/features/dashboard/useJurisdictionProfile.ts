import { useQuery } from '@tanstack/react-query'

export interface JurisdictionProfile {
  code: string
  nameEn: string
  nameTi: string
  region: string
  zone: string
  publicBaseUrl: string
  timezone: string
  defaultCalendar: string
  languages: string[]
  currency: string
  logoAsset: string
}

async function fetchJurisdictionProfile(): Promise<JurisdictionProfile | null> {
  const response = await fetch('/api/v1/jurisdiction-profile')
  if (response.status === 404) {
    return null
  }
  if (!response.ok) {
    throw new Error(`Failed to load jurisdiction profile: ${response.status}`)
  }
  return response.json()
}

export function useJurisdictionProfile() {
  return useQuery({
    queryKey: ['jurisdiction-profile'],
    queryFn: fetchJurisdictionProfile,
  })
}
