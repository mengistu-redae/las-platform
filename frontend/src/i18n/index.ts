import i18n from 'i18next'
import LanguageDetector from 'i18next-browser-languagedetector'
import { initReactI18next } from 'react-i18next'
import en from './en.json'
import ti from './ti.json'

// Supported languages per docs/system-design.md Section 2: Tigrinya and English.
void i18n
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    resources: { en: { translation: en }, ti: { translation: ti } },
    fallbackLng: 'en',
    supportedLngs: ['en', 'ti'],
    interpolation: { escapeValue: false },
  })

export default i18n
