import { AppShell, Anchor, Group, Text } from '@mantine/core'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useJurisdictionProfile } from './useJurisdictionProfile'

/** The post-login landing page. */
export function DashboardPage() {
  const { t } = useTranslation()
  const { data: profile, isLoading } = useJurisdictionProfile()

  return (
    <AppShell header={{ height: 60 }} padding="md">
      <AppShell.Header>
        <Group h="100%" px="md" justify="space-between">
          <Group>
            <Text fw={700}>{t('dashboard.title')}</Text>
            <Anchor component={Link} to="/parties" size="sm">
              {t('parties.title')}
            </Anchor>
            <Anchor component={Link} to="/parcels" size="sm">
              {t('parcels.title')}
            </Anchor>
          </Group>
          <Text size="sm" c="dimmed">
            {isLoading ? t('dashboard.loadingProfile') : profile?.nameEn ?? ''}
          </Text>
        </Group>
      </AppShell.Header>
      <AppShell.Main />
    </AppShell>
  )
}
