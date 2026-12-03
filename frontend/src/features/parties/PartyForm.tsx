import { useState } from 'react'
import { Button, Select, Stack, TextInput } from '@mantine/core'
import { useTranslation } from 'react-i18next'
import { useCreateParty, type CreatePartyInput } from './useParties'

export function PartyForm({ onCreated }: { onCreated?: () => void }) {
  const { t } = useTranslation()
  const createParty = useCreateParty()
  const [form, setForm] = useState<CreatePartyInput>({ partyType: 'NATURAL_PERSON', name: '' })

  const update = (field: keyof CreatePartyInput) => (value: string) =>
    setForm((prev) => ({ ...prev, [field]: value }))

  const submit = () => {
    if (!form.name.trim()) return
    createParty.mutate(form, {
      onSuccess: () => {
        setForm({ partyType: 'NATURAL_PERSON', name: '' })
        onCreated?.()
      },
    })
  }

  return (
    <Stack maw={400} gap="sm">
      <Select
        label={t('parties.partyType')}
        value={form.partyType}
        onChange={(value) => value && update('partyType')(value)}
        data={[
          { value: 'NATURAL_PERSON', label: t('parties.partyTypeNaturalPerson') },
          { value: 'GROUP', label: t('parties.partyTypeGroup') },
          { value: 'NON_NATURAL', label: t('parties.partyTypeNonNatural') },
        ]}
      />
      <TextInput
        label={t('parties.name')}
        value={form.name}
        onChange={(e) => update('name')(e.currentTarget.value)}
        required
      />
      <TextInput
        label={t('parties.idNumber')}
        value={form.idNumber ?? ''}
        onChange={(e) => update('idNumber')(e.currentTarget.value)}
      />
      <TextInput
        label={t('parties.phone')}
        value={form.phone ?? ''}
        onChange={(e) => update('phone')(e.currentTarget.value)}
      />
      <TextInput
        label={t('parties.email')}
        value={form.email ?? ''}
        onChange={(e) => update('email')(e.currentTarget.value)}
      />
      <TextInput
        label={t('parties.address')}
        value={form.address ?? ''}
        onChange={(e) => update('address')(e.currentTarget.value)}
      />
      <Button onClick={submit} loading={createParty.isPending}>
        {t('parties.save')}
      </Button>
    </Stack>
  )
}
