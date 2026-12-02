import { AppShell, Group, Text } from '@mantine/core'
import { useTranslation } from 'react-i18next'
import { useJurisdictionProfile } from './useJurisdictionProfile'

/** The blank post-login landing page for milestone M1. */
export function DashboardPage() {
  const { t } = useTranslation()
  const { data: profile, isLoading } = useJurisdictionProfile()

  return (
    <AppShell header={{ height: 60 }} padding="md">
      <AppShell.Header>
        <Group h="100%" px="md" justify="space-between">
          <Text fw={700}>{t('dashboard.title')}</Text>
          <Text size="sm" c="dimmed">
            {isLoading ? t('dashboard.loadingProfile') : profile?.nameEn ?? ''}
          </Text>
        </Group>
      </AppShell.Header>
      <AppShell.Main />
    </AppShell>
  )
}
