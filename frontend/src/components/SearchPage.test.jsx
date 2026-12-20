import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import SearchPage from './SearchPage'

function page(items, { page = 0, size = 20, total = items.length } = {}) {
  return { items, page, size, total, totalPages: total === 0 ? 0 : Math.ceil(total / size) }
}

function jsonResponse(body, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status }))
}

const drill = { id: 'FIX-001', name: 'Alpha Drill', category: 'TOOLS', priceCents: 10000 }
const notebook = { id: 'FIX-007', name: 'Alpha Notebook', category: 'OFFICE', priceCents: 699 }

function requestedParams() {
  return fetch.mock.calls.map(([url]) => new URL(url, 'http://localhost').searchParams)
}

describe('SearchPage', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn())
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('shows results with total and USD prices', async () => {
    fetch.mockImplementation(() => jsonResponse(page([drill, notebook])))

    render(<SearchPage />)

    expect(await screen.findByText('Alpha Drill')).toBeInTheDocument()
    expect(screen.getByText('$100.00')).toBeInTheDocument()
    expect(screen.getByText('$6.99')).toBeInTheDocument()
    expect(screen.getByText(/2 products found/)).toBeInTheDocument()
  })

  it('debounces typing into a single request', async () => {
    fetch.mockImplementation(() => jsonResponse(page([drill])))
    const user = userEvent.setup()

    render(<SearchPage />)
    await screen.findByText('Alpha Drill')

    await user.type(screen.getByLabelText('Name starts with'), 'alpha')

    await waitFor(() => expect(requestedParams().at(-1).get('q')).toBe('alpha'))
    // initial load + one search for the whole word, nothing per keystroke
    expect(fetch).toHaveBeenCalledTimes(2)
  })

  it('ignores a slow older response that arrives after a newer one', async () => {
    let resolveSlow
    fetch.mockImplementation((url) => {
      const q = new URL(url, 'http://localhost').searchParams.get('q')
      if (q === 'al') {
        return new Promise((resolve) => { resolveSlow = resolve })
      }
      if (q === 'alpha n') return jsonResponse(page([notebook]))
      return jsonResponse(page([]))
    })
    const user = userEvent.setup()

    render(<SearchPage />)
    const input = screen.getByLabelText('Name starts with')

    await user.type(input, 'al')
    await waitFor(() => expect(resolveSlow).toBeDefined(), { timeout: 2000 })

    await user.type(input, 'pha n')
    expect(await screen.findByText('Alpha Notebook')).toBeInTheDocument()

    // the old request finally comes back - it must not replace the newer results
    resolveSlow(new Response(JSON.stringify(page([drill])), { status: 200 }))
    await new Promise((r) => setTimeout(r, 50))

    expect(screen.getByText('Alpha Notebook')).toBeInTheDocument()
    expect(screen.queryByText('Alpha Drill')).not.toBeInTheDocument()
  })

  it('resets to the first page when the category changes', async () => {
    const many = Array.from({ length: 20 }, (_, i) => ({ ...drill, id: `ID-${i}` }))
    fetch.mockImplementation((url) => {
      const p = Number(new URL(url, 'http://localhost').searchParams.get('page'))
      return jsonResponse(page(many, { page: p, total: 45 }))
    })
    const user = userEvent.setup()

    render(<SearchPage />)
    await user.click(await screen.findByRole('button', { name: 'Next' }))
    await waitFor(() => expect(requestedParams().at(-1).get('page')).toBe('1'))
    expect(await screen.findByText('Page 2 of 3')).toBeInTheDocument()

    await user.selectOptions(screen.getByLabelText('Category'), 'OFFICE')

    await waitFor(() => {
      const last = requestedParams().at(-1)
      expect(last.get('category')).toBe('OFFICE')
      expect(last.get('page')).toBe('0')
    })
  })

  it('shows empty and error states', async () => {
    fetch.mockImplementationOnce(() => jsonResponse(page([])))
    const user = userEvent.setup()

    render(<SearchPage />)
    expect(await screen.findByText('No products match your search.')).toBeInTheDocument()

    fetch.mockImplementationOnce(() => jsonResponse({ status: 400, message: 'Unknown category: X' }, 400))
    await user.type(screen.getByLabelText('Name starts with'), 'z')

    expect(await screen.findByRole('alert')).toHaveTextContent('Unknown category: X')
  })
})
