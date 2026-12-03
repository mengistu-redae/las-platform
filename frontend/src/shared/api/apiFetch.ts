import { userManager } from '../../app/auth/userManager'

/** fetch(), with the signed-in user's OIDC access token attached as a Bearer header. */
export async function apiFetch(input: RequestInfo, init: RequestInit = {}): Promise<Response> {
  const user = await userManager.getUser()
  const headers = new Headers(init.headers)
  if (user?.access_token) {
    headers.set('Authorization', `Bearer ${user.access_token}`)
  }
  return fetch(input, { ...init, headers })
}
