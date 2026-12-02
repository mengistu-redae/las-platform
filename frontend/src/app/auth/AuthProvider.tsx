import type { ReactNode } from 'react'
import { AuthProvider as OidcAuthProvider, type AuthProviderProps } from 'react-oidc-context'

// A generic OIDC configuration, not a Keycloak-specific one: any OIDC-compliant identity
// provider works (Section 2 of docs/system-design.md names Keycloak as the deployed IdP).
const oidcConfig: AuthProviderProps = {
  authority: import.meta.env.VITE_OIDC_AUTHORITY,
  client_id: import.meta.env.VITE_OIDC_CLIENT_ID,
  redirect_uri: window.location.origin,
  scope: 'openid profile',
  onSigninCallback: () => {
    window.history.replaceState({}, document.title, window.location.pathname)
  },
}

export function AuthProvider({ children }: { children: ReactNode }) {
  return <OidcAuthProvider {...oidcConfig}>{children}</OidcAuthProvider>
}
