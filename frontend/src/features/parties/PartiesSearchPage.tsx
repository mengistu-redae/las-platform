import { useState } from 'react'
import { Group, Stack, Table, Text, TextInput, Title } from '@mantine/core'
import { useTranslation } from 'react-i18next'
import { PartyForm } from './PartyForm'
import { useSearchParties } from './useParties'

function maskedField(value: string | null, t: (key: string) => string) {
  return value ?? <Text component="span" c="dimmed" fs="italic">{t('parties.hiddenField')}</Text>
}

export function PartiesSearchPage() {
  const { t } = useTranslation()
  const [query, setQuery] = useState('')
  const { data: parties, isLoading } = useSearchParties(query)

  return (
    <Stack p="md" gap="lg">
      <Title order={2}>{t('parties.title')}</Title>

      <Group align="flex-start" gap="xl">
        <Stack flex={1}>
          <TextInput
            placeholder={t('parties.searchPlaceholder')}
            value={query}
            onChange={(e) => setQuery(e.currentTarget.value)}
          />
          {isLoading && <Text size="sm">{t('dashboard.loadingProfile')}</Text>}
          {!isLoading && query && parties?.length === 0 && (
            <Text size="sm" c="dimmed">
              {t('parties.noResults')}
            </Text>
          )}
          {parties && parties.length > 0 && (
            <Table>
              <Table.Thead>
                <Table.Tr>
                  <Table.Th>{t('parties.name')}</Table.Th>
                  <Table.Th>{t('parties.idNumber')}</Table.Th>
                  <Table.Th>{t('parties.phone')}</Table.Th>
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {parties.map((party) => (
                  <Table.Tr key={party.id}>
                    <Table.Td>{maskedField(party.name, t)}</Table.Td>
                    <Table.Td>{maskedField(party.idNumber, t)}</Table.Td>
                    <Table.Td>{maskedField(party.phone, t)}</Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          )}
        </Stack>

        <Stack>
          <Title order={4}>{t('parties.newParty')}</Title>
          <PartyForm onCreated={() => setQuery((q) => q)} />
        </Stack>
      </Group>
    </Stack>
  )
}
