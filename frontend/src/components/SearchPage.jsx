import { useState } from 'react'
import { useDebouncedValue } from '../hooks/useDebouncedValue'
import { useProductSearch } from '../hooks/useProductSearch'
import ResultsTable from './ResultsTable'
import Pager from './Pager'

const CATEGORIES = ['TOOLS', 'OFFICE', 'ELECTRONICS']
const MAX_QUERY_LENGTH = 80

export default function SearchPage() {
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('')
  const [page, setPage] = useState(0)

  const debouncedQuery = useDebouncedValue(query.trim(), 300)
  const { data, loading, error } = useProductSearch({ q: debouncedQuery, category, page })

  function onQueryChange(e) {
    setQuery(e.target.value)
    setPage(0)
  }

  function onCategoryChange(e) {
    setCategory(e.target.value)
    setPage(0)
  }

  return (
    <main className="container py-4">
      <h1 className="h3 mb-4">Product search</h1>

      <form className="row g-3 mb-3" role="search" onSubmit={(e) => e.preventDefault()}>
        <div className="col-md-8">
          <label htmlFor="search-name" className="form-label">Name starts with</label>
          <input
            id="search-name"
            type="search"
            className="form-control"
            placeholder="e.g. alpha"
            maxLength={MAX_QUERY_LENGTH}
            value={query}
            onChange={onQueryChange}
            autoComplete="off"
          />
        </div>
        <div className="col-md-4">
          <label htmlFor="search-category" className="form-label">Category</label>
          <select id="search-category" className="form-select" value={category} onChange={onCategoryChange}>
            <option value="">All categories</option>
            {CATEGORIES.map((c) => (
              <option key={c} value={c}>{c}</option>
            ))}
          </select>
        </div>
      </form>

      <div aria-live="polite">
        {error && (
          <div className="alert alert-danger" role="alert">
            Couldn't load results: {error}
          </div>
        )}

        {!error && data && (
          <p className="text-muted mb-2">
            {data.total} {data.total === 1 ? 'product' : 'products'} found
            {loading && <span className="ms-2 spinner-border spinner-border-sm" role="status" aria-label="Loading" />}
          </p>
        )}

        {!error && !data && loading && <p className="text-muted">Loading…</p>}
      </div>

      {!error && data && data.items.length === 0 && !loading && (
        <p className="alert alert-secondary">No products match your search.</p>
      )}

      {!error && data && data.items.length > 0 && (
        <>
          <ResultsTable items={data.items} />
          <Pager
            page={data.page}
            totalPages={data.totalPages}
            disabled={loading}
            onChange={setPage}
          />
        </>
      )}
    </main>
  )
}
