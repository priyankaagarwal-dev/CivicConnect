import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { mediaUrl } from '../services/apiClient.js';
import { complaintService } from '../services/complaintService.js';
import { useAuth } from '../context/AuthContext.jsx';
import { formatDateTime, useMeta } from '../lib/meta.js';
import StatusBadge from '../components/StatusBadge.jsx';
import StatusTrack from '../components/StatusTrack.jsx';
import LocationMap from '../components/LocationMap.jsx';

function StatusPanel({ report, onUpdated }) {
  const { meta, statusLabel } = useMeta();
  const [note, setNote] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (!meta) return <p className="text-sm text-steel">Loading transitions…</p>;
  const nextStatuses = meta.transitions[report.status] || [];

  if (nextStatuses.length === 0) {
    return (
      <p className="text-sm text-steel">
        This report is {statusLabel(report.status).toLowerCase()} and cannot move to another status.
      </p>
    );
  }

  async function move(targetStatus) {
    setError('');
    if (targetStatus === 'REJECTED' && !note.trim()) {
      setError('Add a reason before rejecting this report.');
      return;
    }
    setBusy(true);
    try {
      const updated = await complaintService.updateStatus(report.id, {
        status: targetStatus,
        note: note.trim(),
      });
      setNote('');
      onUpdated(updated);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <label className="label" htmlFor="note">
        Note for the citizen <span className="font-normal text-steel">(required to reject)</span>
      </label>
      <textarea
        id="note"
        rows={2}
        className="field"
        value={note}
        maxLength={500}
        onChange={(e) => setNote(e.target.value)}
        placeholder="Crew scheduled for Thursday morning"
      />
      <div className="mt-3 flex flex-wrap gap-2">
        {nextStatuses.map((status) => (
          <button
            key={status}
            type="button"
            disabled={busy}
            onClick={() => move(status)}
            className={status === 'REJECTED' ? 'btn-quiet text-brick' : 'btn-dark'}
          >
            {status === 'RESOLVED'
              ? 'Mark resolved'
              : status === 'REJECTED'
              ? 'Reject report'
              : `Mark ${statusLabel(status).toLowerCase()}`}
          </button>
        ))}
      </div>
      {error && (
        <p role="alert" className="mt-3 text-sm font-medium text-brick">
          {error}
        </p>
      )}
    </div>
  );
}

function DepartmentPanel({ report, onUpdated }) {
  const { meta } = useMeta();
  const [departmentId, setDepartmentId] = useState(String(report.department?.id || ''));
  const [note, setNote] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setDepartmentId(String(report.department?.id || ''));
  }, [report.department?.id]);

  if (!meta) return null;

  async function assign(e) {
    e.preventDefault();
    setError('');
    if (!departmentId || Number(departmentId) === report.department?.id) {
      setError('Pick a different department to reassign.');
      return;
    }
    setBusy(true);
    try {
      const updated = await complaintService.assignDepartment(report.id, {
        departmentId: Number(departmentId),
        note: note.trim(),
      });
      setNote('');
      onUpdated(updated);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={assign} className="space-y-3">
      <div className="grid gap-3 sm:grid-cols-2">
        <div>
          <label className="label" htmlFor="dept-select">Assigned department</label>
          <select
            id="dept-select"
            className="field"
            value={departmentId}
            onChange={(e) => setDepartmentId(e.target.value)}
          >
            {meta.departments.map((d) => (
              <option key={d.id} value={d.id}>{d.name}</option>
            ))}
          </select>
        </div>
        <div>
          <label className="label" htmlFor="dept-note">
            Reason <span className="font-normal text-steel">(optional)</span>
          </label>
          <input
            id="dept-note"
            className="field"
            value={note}
            maxLength={500}
            onChange={(e) => setNote(e.target.value)}
            placeholder="Also affects nearby storm drain"
          />
        </div>
      </div>
      <button type="submit" className="btn-quiet" disabled={busy}>
        {busy ? 'Reassigning…' : 'Assign department'}
      </button>
      {error && (
        <p role="alert" className="text-sm font-medium text-brick">
          {error}
        </p>
      )}
    </form>
  );
}

export default function ReportDetail() {
  const { id } = useParams();
  const { user } = useAuth();
  const { categoryLabel } = useMeta();
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');
  const isAdmin = user.role === 'ROLE_ADMIN';

  useEffect(() => {
    setError('');
    setReport(null);
    complaintService
      .getById(id)
      .then(setReport)
      .catch((err) => setError(err.message));
  }, [id]);

  const back = isAdmin ? '/dashboard' : '/reports';

  if (error) {
    return (
      <div>
        <p role="alert" className="text-brick">{error}</p>
        <Link to={back} className="mt-4 inline-block font-bold underline">Go back</Link>
      </div>
    );
  }

  if (!report) return <p className="text-steel">Loading report…</p>;

  const lat = Number(report.latitude);
  const lng = Number(report.longitude);

  return (
    <div className="space-y-8">
      <div>
        <Link to={back} className="text-sm font-bold text-steel underline">
          {isAdmin ? 'Back to dashboard' : 'Back to my reports'}
        </Link>
        <div className="mt-3 flex flex-wrap items-start justify-between gap-3">
          <div>
            <h1 className="text-3xl font-extrabold tracking-tight">{report.title}</h1>
            <p className="mt-1 text-steel">
              {report.ticketId} · {categoryLabel(report.category)}
              {report.department?.name ? ` · ${report.department.name}` : ''}
              {isAdmin && report.reporterName ? ` · Reported by ${report.reporterName}` : ''}
            </p>
          </div>
          <StatusBadge status={report.status} />
        </div>
      </div>

      <section className="rounded-md border border-line bg-white p-5 sm:p-6">
        <StatusTrack status={report.status} />
      </section>

      {isAdmin && (
        <section className="space-y-6 rounded-md border-2 border-ink bg-white p-5 sm:p-6">
          <div>
            <h2 className="mb-3 text-lg font-extrabold">Update status</h2>
            <StatusPanel report={report} onUpdated={setReport} />
          </div>
          <div className="border-t border-line pt-5">
            <h2 className="mb-3 text-lg font-extrabold">Department routing</h2>
            <DepartmentPanel report={report} onUpdated={setReport} />
          </div>
        </section>
      )}

      <div className="grid gap-8 md:grid-cols-2">
        <section>
          <h2 className="mb-3 text-lg font-extrabold">Evidence</h2>
          {report.images?.length > 0 ? (
            <div className="grid grid-cols-2 gap-3">
              {report.images.map((img) => (
                <a key={img.filename} href={mediaUrl(img.url)} target="_blank" rel="noreferrer">
                  <img
                    src={mediaUrl(img.url)}
                    alt={img.originalFilename || `Photo of ${report.title}`}
                    className="aspect-square w-full rounded-md border border-line bg-white object-cover"
                  />
                </a>
              ))}
            </div>
          ) : (
            <p className="rounded-md border border-dashed border-steel/40 bg-white px-4 py-6 text-sm text-steel">
              No photos attached to this report.
            </p>
          )}
          {report.description && (
            <p className="mt-4 whitespace-pre-line leading-relaxed">{report.description}</p>
          )}
        </section>

        <section>
          <h2 className="mb-3 text-lg font-extrabold">Location</h2>
          <LocationMap position={{ lat, lng }} height={240} />
          <p className="mt-2 text-sm text-steel">
            {report.address || `${lat.toFixed(5)}, ${lng.toFixed(5)}`}
          </p>
          <a
            className="mt-1 inline-block text-sm font-bold underline"
            target="_blank"
            rel="noreferrer"
            href={`https://www.openstreetmap.org/?mlat=${lat}&mlon=${lng}#map=18/${lat}/${lng}`}
          >
            Open in OpenStreetMap
          </a>
        </section>
      </div>

      <section>
        <h2 className="mb-3 text-lg font-extrabold">History</h2>
        <ol className="space-y-4 border-l-4 border-dashed border-line pl-5">
          {report.statusHistory.map((entry) => (
            <li key={entry.id} className="relative">
              <span aria-hidden className="absolute -left-[30px] top-1 h-3.5 w-3.5 border-[3px] border-ink bg-signal" />
              <div className="flex flex-wrap items-center gap-2">
                <StatusBadge status={entry.toStatus} />
                {entry.fromStatus && entry.fromStatus !== entry.toStatus && (
                  <span className="text-xs text-steel">from {entry.fromStatus.replace('_', ' ')}</span>
                )}
              </div>
              {entry.note && <p className="mt-1">{entry.note}</p>}
              <p className="mt-0.5 text-xs text-steel">
                {formatDateTime(entry.createdAt)}
                {entry.changedByName && isAdmin ? ` · ${entry.changedByName}` : ''}
              </p>
            </li>
          ))}
        </ol>
      </section>
    </div>
  );
}
