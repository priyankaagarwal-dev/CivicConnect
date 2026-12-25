import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { complaintService } from '../services/complaintService.js';
import { timeAgo, useMeta } from '../lib/meta.js';
import StatusBadge from '../components/StatusBadge.jsx';

function Figure({ value, label }) {
  return (
    <div className="px-5 py-4 first:pl-0 sm:px-6">
      <p className="text-3xl font-extrabold tabular-nums tracking-tight">{value}</p>
      <p className="mt-0.5 text-sm text-steel">{label}</p>
    </div>
  );
}

export default function Dashboard() {
  const { meta, categoryLabel } = useMeta();
  const [stats, setStats] = useState(null);
  const [data, setData] = useState(null);
  const [filters, setFilters] = useState({ status: '', category: '', departmentId: '', search: '' });
  const [searchInput, setSearchInput] = useState('');
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');

  useEffect(() => {
    complaintService
      .stats()
      .then(setStats)
      .catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    setError('');
    setData(null);
    complaintService
      .listAll({ ...filters, page, size: 15 })
      .then(setData)
      .catch((err) => setError(err.message));
  }, [filters, page]);

  const setFilter = (key) => (e) => {
    setPage(0);
    setFilters((prev) => ({ ...prev, [key]: e.target.value }));
  };

  function submitSearch(e) {
    e.preventDefault();
    setPage(0);
    setFilters((prev) => ({ ...prev, search: searchInput.trim() }));
  }

  function clearFilters() {
    setSearchInput('');
    setPage(0);
    setFilters({ status: '', category: '', departmentId: '', search: '' });
  }

  const maxCategoryCount = stats
    ? Math.max(1, ...Object.values(stats.byCategory || {}))
    : 1;

  return (
    <div>
      <h1 className="text-3xl font-extrabold tracking-tight">All reports</h1>
      <p className="mt-1 text-steel">Review evidence, assign departments, and update complaint status.</p>

      {error && (
        <p role="alert" className="mt-4 rounded-md bg-[#F8E1DD] px-3 py-2 text-sm font-medium text-brick">
          {error}
        </p>
      )}

      {stats && (
        <>
          <div className="mt-6 flex flex-wrap divide-x divide-line border-y border-line py-1">
            <Figure value={stats.total} label="Total reports" />
            <Figure value={stats.byStatus.SUBMITTED || 0} label="Waiting for review" />
            <Figure
              value={(stats.byStatus.UNDER_REVIEW || 0) + (stats.byStatus.IN_PROGRESS || 0)}
              label="In review / progress"
            />
            <Figure value={stats.byStatus.RESOLVED || 0} label="Resolved" />
            <Figure
              value={stats.avgResolutionHours == null ? 'None yet' : `${stats.avgResolutionHours} hr`}
              label="Avg. time to resolve"
            />
          </div>

          {stats.total > 0 && (
            <section className="mt-6 rounded-md border border-line bg-white p-5">
              <h2 className="mb-3 text-sm font-extrabold uppercase tracking-wider text-steel">By category</h2>
              <div className="grid gap-2.5 sm:grid-cols-2">
                {Object.entries(stats.byCategory)
                  .filter(([, count]) => count > 0)
                  .sort(([, a], [, b]) => b - a)
                  .map(([cat, count]) => (
                    <div key={cat} className="space-y-1">
                      <div className="flex justify-between text-xs font-semibold">
                        <span>{categoryLabel(cat)}</span>
                        <span className="tabular-nums text-steel">{count}</span>
                      </div>
                      <div className="h-2 overflow-hidden rounded bg-paper">
                        <div
                          className="h-full bg-signal"
                          style={{ width: `${(count / maxCategoryCount) * 100}%` }}
                        />
                      </div>
                    </div>
                  ))}
              </div>
            </section>
          )}
        </>
      )}

      <div className="mt-6 flex flex-wrap items-center gap-3">
        <select
          aria-label="Filter by status"
          className="field !w-auto"
          value={filters.status}
          onChange={setFilter('status')}
        >
          <option value="">All statuses</option>
          {meta?.statuses.map((s) => <option key={s.id} value={s.id}>{s.label}</option>)}
        </select>

        <select
          aria-label="Filter by category"
          className="field !w-auto"
          value={filters.category}
          onChange={setFilter('category')}
        >
          <option value="">All categories</option>
          {meta?.categories.map((c) => <option key={c.id} value={c.id}>{c.label}</option>)}
        </select>

        <select
          aria-label="Filter by department"
          className="field !w-auto"
          value={filters.departmentId}
          onChange={setFilter('departmentId')}
        >
          <option value="">All departments</option>
          {meta?.departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
        </select>

        <form onSubmit={submitSearch} className="flex flex-1 gap-2 sm:max-w-xs">
          <input
            aria-label="Search complaints"
            className="field"
            placeholder="Search title, ticket, or address"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
          />
          <button type="submit" className="btn-dark">Search</button>
        </form>

        {(filters.status || filters.category || filters.departmentId || filters.search) && (
          <button type="button" className="btn-quiet" onClick={clearFilters}>
            Clear
          </button>
        )}
      </div>

      {!data && !error && <p className="mt-8 text-steel">Loading reports…</p>}

      {data?.items.length === 0 && (
        <p className="mt-8 rounded-md border border-dashed border-steel/50 bg-white p-8 text-center text-steel">
          No reports match these filters.
        </p>
      )}

      {data?.items.length > 0 && (
        <ul className="mt-4 divide-y divide-line overflow-hidden rounded-md border border-line bg-white">
          {data.items.map((item) => (
            <li key={item.id}>
              <Link
                to={`/reports/${item.id}`}
                className="grid items-center gap-x-4 gap-y-1 px-5 py-3.5 hover:bg-paper sm:grid-cols-[1fr_auto_auto]"
              >
                <div className="min-w-0">
                  <p className="truncate font-bold">{item.title}</p>
                  <p className="truncate text-sm text-steel">
                    {item.ticketId} · {categoryLabel(item.category)} · {item.department?.name}
                    {item.address ? ` · ${item.address}` : ''}
                  </p>
                </div>
                <StatusBadge status={item.status} />
                <p className="text-sm tabular-nums text-steel sm:w-24 sm:text-right">
                  {timeAgo(item.createdAt)}
                </p>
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
