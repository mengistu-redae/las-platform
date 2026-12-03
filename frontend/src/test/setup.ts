import '@testing-library/jest-dom/vitest'

// jsdom does not implement matchMedia; Mantine's MantineProvider needs it to detect color scheme.
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: (query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addEventListener: () => {},
    removeEventListener: () => {},
    addListener: () => {},
    removeListener: () => {},
    dispatchEvent: () => false,
  }),
})

// jsdom does not implement ResizeObserver; Mantine's ScrollArea (used by Select, etc.) needs it.
class ResizeObserverStub {
  observe() {}
  unobserve() {}
  disconnect() {}
}
// eslint-disable-next-line @typescript-eslint/no-explicit-any
;(window as any).ResizeObserver = ResizeObserverStub
