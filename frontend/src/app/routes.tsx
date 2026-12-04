import { createBrowserRouter } from 'react-router-dom'
import { RequireAuth } from './auth/RequireAuth'
import { DashboardPage } from '../features/dashboard/DashboardPage'
import { PartiesSearchPage } from '../features/parties/PartiesSearchPage'
import { ParcelExplorerPage } from '../features/parcels/ParcelExplorerPage'

export const router = createBrowserRouter([
  {
    path: '/',
    element: (
      <RequireAuth>
        <DashboardPage />
      </RequireAuth>
    ),
  },
  {
    path: '/parties',
    element: (
      <RequireAuth>
        <PartiesSearchPage />
      </RequireAuth>
    ),
  },
  {
    path: '/parcels',
    element: (
      <RequireAuth>
        <ParcelExplorerPage />
      </RequireAuth>
    ),
  },
])
