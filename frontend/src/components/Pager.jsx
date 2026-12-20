// API rejects page > 1000, so don't offer pages we can't fetch
const LAST_PAGE_INDEX = 1000

export default function Pager({ page, totalPages, disabled, onChange }) {
  if (totalPages <= 1) return null
  const lastPage = Math.min(totalPages - 1, LAST_PAGE_INDEX)

  return (
    <nav aria-label="Search results pages" className="d-flex align-items-center gap-3">
      <button
        type="button"
        className="btn btn-outline-primary"
        disabled={disabled || page === 0}
        onClick={() => onChange(page - 1)}
      >
        Previous
      </button>
      <span>Page {page + 1} of {totalPages}</span>
      <button
        type="button"
        className="btn btn-outline-primary"
        disabled={disabled || page >= lastPage}
        onClick={() => onChange(page + 1)}
      >
        Next
      </button>
    </nav>
  )
}
