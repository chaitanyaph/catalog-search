import { formatPrice } from '../format'

export default function ResultsTable({ items }) {
  return (
    <div className="table-responsive">
      <table className="table table-striped align-middle">
        <thead>
          <tr>
            <th scope="col">ID</th>
            <th scope="col">Name</th>
            <th scope="col">Category</th>
            <th scope="col" className="text-end">Price</th>
          </tr>
        </thead>
        <tbody>
          {items.map((p) => (
            <tr key={p.id}>
              <td className="font-monospace small">{p.id}</td>
              <td>{p.name}</td>
              <td>{p.category}</td>
              <td className="text-end">{formatPrice(p.priceCents)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
