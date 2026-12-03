import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MantineProvider } from '@mantine/core'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { PartiesSearchPage } from './PartiesSearchPage'
import '../../i18n'

function renderPage() {
  const queryClient = new QueryClient()
  return render(
    <MantineProvider>
      <QueryClientProvider client={queryClient}>
        <PartiesSearchPage />
      </QueryClientProvider>
    </MantineProvider>,
  )
}

describe('PartiesSearchPage', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => [
          { id: '1', partyType: 'NATURAL_PERSON', name: 'Abebe Kebede', idNumber: null, phone: null, email: null, address: null, version: 1 },
        ],
      } as Response),
    )
  })

  it('searches and shows a masked field as hidden rather than blank', async () => {
    renderPage()
    const user = userEvent.setup()

    await user.type(screen.getByPlaceholderText(/search by name/i), 'Abebe')

    await waitFor(() => expect(screen.getByText('Abebe Kebede')).toBeInTheDocument());
    expect(screen.getAllByText(/hidden for your role/i).length).toBeGreaterThan(0)
  })
})
