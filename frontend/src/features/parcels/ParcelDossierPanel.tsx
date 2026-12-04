import { Badge, Stack, Text, Timeline, Title } from '@mantine/core'
import { useTranslation } from 'react-i18next'
import { useParcelDossier } from './useParcels'

/** Section 5.5: "the dossier shows previous boundaries" — a version timeline, oldest first. */
export function ParcelDossierPanel({ parcelId }: { parcelId: string }) {
  const { t } = useTranslation()
  const { data: dossier, isLoading } = useParcelDossier(parcelId)

  if (isLoading || !dossier) {
    return <Text size="sm">{t('dashboard.loadingProfile')}</Text>
  }

  const boundaries = [...dossier.previousBoundaries, dossier.current]

  return (
    <Stack>
      <Title order={5}>{t('parcels.dossier.title')}</Title>
      <Timeline active={boundaries.length - 1} bulletSize={20} lineWidth={2}>
        {boundaries.map((boundary) => (
          <Timeline.Item
            key={boundary.id}
            title={boundary.displayAlias ?? boundary.localParcelNo}
          >
            <Text size="sm" c="dimmed">
              {boundary.localParcelNo} &middot; {boundary.areaM2.toFixed(2)} m&sup2;
            </Text>
            <Badge
              size="sm"
              color={boundary.lifecycleStatus === 'RETIRED' ? 'gray' : 'green'}
            >
              {boundary.lifecycleStatus}
            </Badge>
          </Timeline.Item>
        ))}
      </Timeline>

      {dossier.lineage.length > 0 && (
        <>
          <Title order={6}>{t('parcels.dossier.lineageTitle')}</Title>
          {dossier.lineage.map((step) => (
            <Text size="sm" key={`${step.parentId}-${step.childId}`}>
              {step.lineageType}: {step.parentId.slice(0, 8)} &rarr; {step.childId.slice(0, 8)}
            </Text>
          ))}
        </>
      )}
    </Stack>
  )
}
