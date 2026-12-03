import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiFetch } from '../../shared/api/apiFetch'

export interface Party {
  id: string
  partyType: string
  name: string | null
  idNumber: string | null
  phone: string | null
  email: string | null
  address: string | null
  version: number
}

export interface CreatePartyInput {
  partyType: string
  name: string
  idNumber?: string
  phone?: string
  email?: string
  address?: string
}

async function fetchJson<T>(input: RequestInfo, init?: RequestInit): Promise<T> {
  const response = await apiFetch(input, init)
  if (!response.ok) {
    throw new Error(`Request failed: ${response.status}`)
  }
  return response.json()
}

export function useSearchParties(query: string) {
  return useQuery({
    queryKey: ['parties', 'search', query],
    queryFn: () => fetchJson<Party[]>(`/api/v1/parties?q=${encodeURIComponent(query)}`),
    enabled: query.trim().length > 0,
  })
}

export function useCreateParty() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: CreatePartyInput) =>
      fetchJson<Party>('/api/v1/parties', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(input),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['parties', 'search'] })
    },
  })
}
