export const PAGE_SIZE = 20

export async function searchProducts({ q, category, page, size = PAGE_SIZE }, signal) {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (q) params.set('q', q)
  if (category) params.set('category', category)

  const res = await fetch(`/api/products/search?${params}`, { signal })
  if (!res.ok) {
    let message = `Search failed (${res.status})`
    try {
      const body = await res.json()
      if (body?.message) message = body.message
    } catch {
      // body wasn't JSON, keep the generic message
    }
    throw new Error(message)
  }
  return res.json()
}
