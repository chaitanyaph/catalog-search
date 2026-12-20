import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

// vitest doesn't run with globals here, so RTL can't register this itself
afterEach(() => cleanup())
