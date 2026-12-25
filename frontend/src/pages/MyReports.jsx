import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { complaintService } from '../services/complaintService.js';
import { formatDate, useMeta } from '../lib/meta.js';
import StatusBadge from '../components/StatusBadge.jsx';
import StatusTrack from '../components/StatusTrack.jsx';

function StatTile({ value, label }) {
  return (
    <div className="px-5 py-4 first:pl-0 sm:px-6">
      <p className="text-3xl font-extrabold tabular-nums tracking-tight">{value}</p>
      <p className="mt-0.5 text-sm text-steel">{label}</p>
    </div>
  );
}

export default function MyReports() {
  const { categoryLabel } = useMeta();
  const [stats, setStats] = useState(null);
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');

  useEffect(() => {
    complaintService
      .myStats()
      .then(setStats)
      .catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    setError('');
    setData(null);
    complaintService
      .listMine({ page, size: 15 })
      .then(setData)
      .catch((err) => setError(err.message));
  }, [page]);

  return (
    <div>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-3xl font-extrabold tracking-tight">My reports</h1>
          <p className="mt-1 text-steel">Track every issue you have submitted until it is closed.</p>
        </div>
        <Link to="/reports/new" className="btn-primary">Report an issue</Link>
      </div>

      {error && (
        <p role="alert" className="mt-6 rounded-md bg-[#F8E1DD] px-3 py-2 text-sm font-medium text-brick">
          {error}
        </p>
      )}

      {stats && (
        <div className="mt-6 flex flex-wrap divide-x divide-line border-y border-line py-1">
          <StatTile value={stats.total} label="Total reports" />
          <StatTile value={stats.pending} label="Open / pending" />
          <StatTile value={stats.resolved} label="Resolved" />
          <StatTile value={stats.rejected} label="Rejected" />
        </div>
      )}

      {!data && !error && <p className="mt-8 text-steel">Loading your reports…</p>}

      {data?.items.length === 0 && (
        <div className="mt-8 rounded-md border border-dashed border-steel/50 bg-white p-8 text-center">
          <p className="font-semibold">You have not reported anything yet.</p>
          <p className="mt-1 text-sm text-steel">Spotted a pothole or broken streetlight? Drop a pin and send it in.</p>
          <Link to="/reports/new" className="btn-primary mt-4">Report your first issue</Link>
        </div>
      )}

      {data?.items.length > 0 && (
        <ul className="mt-6 divide-y divide-line overflow-hidden rounded-md border border-line bg-white">
          {data.items.map((item) => (
            <li key={item.id}>
              <Link to={`/reports/${item.id}`} className="block px-5 py-4 hover:bg-paper">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <p className="font-bold">{item.title}</p>
                    <p className="mt-0.5 text-sm text-steel">
                      {item.ticketId} · {categoryLabel(item.category)} · {item.department?.name} · {formatDate(item.createdAt)}
                    </p>
                  </div>
                  <StatusBadge status={item.status} />
                </div>
                <div className="mt-4">
                  <StatusTrack status={item.status} compact />
                </div>
              </Link>
            </li>
          ))}
        </ul>
      )}

      {data && data.totalPages > 1 && (
        <div className="mt-4 flex items-center justify-between text-sm">
          <button type="button" className="btn-quiet" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </button>
          <span className="text-steel">Page {data.page + 1} of {data.totalPages}</span>
          <button
            type="button"
            className="btn-quiet"
            disabled={page + 1 >= data.totalPages}
            onClick={() => setPage((p) => p + 1)}
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}
