import { useEffect, useRef, useState } from 'react'
import { searchProducts } from '../api/products'

/**
 * Runs a search whenever the inputs change. Each new search aborts the previous one,
 * and on top of that we only accept a response if it belongs to the latest request -
 * abort isn't guaranteed to win the race if the response is already being parsed.
 */
export function useProductSearch({ q, category, page }) {
  const [state, setState] = useState({ data: null, loading: true, error: null })
  const latestRequest = useRef(0)

  useEffect(() => {
    const requestId = ++latestRequest.current
    const controller = new AbortController()

    setState((prev) => ({ ...prev, loading: true, error: null }))

    searchProducts({ q, category, page }, controller.signal)
      .then((data) => {
        if (requestId === latestRequest.current) {
          setState({ data, loading: false, error: null })
        }
      })
      .catch((err) => {
        if (err.name === 'AbortError' || requestId !== latestRequest.current) return
        setState({ data: null, loading: false, error: err.message })
      })

    return () => controller.abort()
  }, [q, category, page])

  return state
}
