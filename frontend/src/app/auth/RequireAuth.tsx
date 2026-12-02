import type { ReactNode } from 'react'
import { useEffect } from 'react'
import { useAuth } from 'react-oidc-context'
import { Center, Loader } from '@mantine/core'

/** Redirects to the identity provider's login page until the viewer is authenticated. */
export function RequireAuth({ children }: { children: ReactNode }) {
  const auth = useAuth()

  useEffect(() => {
    if (!auth.isLoading && !auth.isAuthenticated && !auth.activeNavigator) {
      void auth.signinRedirect()
    }
  }, [auth])

  if (!auth.isAuthenticated) {
    return (
      <Center h="100vh">
        <Loader />
      </Center>
    )
  }

  return children
}
