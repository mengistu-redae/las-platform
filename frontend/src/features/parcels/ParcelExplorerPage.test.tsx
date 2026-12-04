import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MantineProvider } from '@mantine/core'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ParcelExplorerPage } from './ParcelExplorerPage'
import '../../i18n'

function renderPage() {
  const queryClient = new QueryClient()
  return render(
    <MantineProvider>
      <QueryClientProvider client={queryClient}>
        <ParcelExplorerPage />
      </QueryClientProvider>
    </MantineProvider>,
  )
}

describe('ParcelExplorerPage', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => [
          {
            id: 'p1',
            nationalParcelId: null,
            localParcelNo: 'ZZZ-01-0001',
            displayAlias: null,
            legacyParcelNos: [],
            kebeleCode: '01',
            geometry: { type: 'Polygon', coordinates: [] },
            areaM2: 123.45,
            accuracyClass: 'GNSS_SURVEY',
            surveySourceId: null,
            surveyorId: null,
            surveyDate: null,
            landUse: 'RESIDENTIAL',
            lifecycleStatus: 'REGISTERED',
            origin: 'ADJUDICATION',
            version: 1,
          },
        ],
      } as Response),
    )
  })

  it('searches and lists a matching parcel', async () => {
    renderPage()
    const user = userEvent.setup()

    await user.type(screen.getByPlaceholderText(/search by parcel number/i), 'ZZZ')

    await waitFor(() => expect(screen.getByText('ZZZ-01-0001')).toBeInTheDocument())
  })
})
