import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { complaintService } from '../services/complaintService.js';
import { useMeta } from '../lib/meta.js';
import LocationMap from '../components/LocationMap.jsx';

const MAX_FILES = 4;
const MAX_MB = 5;
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

export default function NewReport() {
  const navigate = useNavigate();
  const { meta, metaError } = useMeta();
  const [files, setFiles] = useState([]);
  const [category, setCategory] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [address, setAddress] = useState('');
  const [position, setPosition] = useState(null);
  const [locating, setLocating] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const previews = useMemo(
    () => files.map((file) => ({ name: file.name, url: URL.createObjectURL(file) })),
    [files]
  );

  // Release temporary preview blob URLs whenever the selected file list changes or unmounts.
  useEffect(() => () => previews.forEach((p) => URL.revokeObjectURL(p.url)), [previews]);

  function addFiles(e) {
    setError('');
    const picked = Array.from(e.target.files || []);
    e.target.value = '';

    const invalidType = picked.find((f) => !ALLOWED_TYPES.includes(f.type));
    if (invalidType) {
      setError(`${invalidType.name} is not supported. Upload JPEG, PNG, or WebP images.`);
      return;
    }

    const tooBig = picked.find((f) => f.size > MAX_MB * 1024 * 1024);
    if (tooBig) {
      setError(`${tooBig.name} is larger than ${MAX_MB} MB.`);
      return;
    }

    const next = [...files, ...picked];
    if (next.length > MAX_FILES) {
      setError(`You can attach up to ${MAX_FILES} images.`);
    }
    setFiles(next.slice(0, MAX_FILES));
  }

  function useMyLocation() {
    setError('');
    if (!navigator.geolocation) {
      setError('Your browser cannot share its location. Tap the map to drop a pin.');
      return;
    }
    setLocating(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setPosition({ lat: pos.coords.latitude, lng: pos.coords.longitude });
        setLocating(false);
      },
      () => {
        setLocating(false);
        setError('Could not read your location. Allow location access or tap the map to drop a pin.');
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  }

  async function submit(e) {
    e.preventDefault();
    setError('');

    if (!category) return setError('Choose a category for the issue.');
    if (title.trim().length < 3) return setError('Add a short title (at least 3 characters).');
    if (!position) return setError('Set the location using GPS or by tapping the map.');

    const formData = new FormData();
    formData.append('category', category);
    formData.append('title', title.trim());
    formData.append('description', description.trim());
    formData.append('address', address.trim());
    formData.append('latitude', position.lat.toFixed(7));
    formData.append('longitude', position.lng.toFixed(7));
    files.forEach((file) => formData.append('images', file));

    setBusy(true);
    try {
      const created = await complaintService.create(formData);
      navigate(`/reports/${created.id}`, { replace: true });
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit} className="mx-auto max-w-2xl space-y-8" noValidate>
      <div>
        <h1 className="text-3xl font-extrabold tracking-tight">Report an issue</h1>
        <p className="mt-1 text-steel">Pick a category, mark where it is on the map, and we will route it to the right department.</p>
      </div>

      {metaError && (
        <p role="alert" className="rounded-md bg-[#F8E1DD] px-3 py-2 text-sm font-medium text-brick">
          {metaError}
        </p>
      )}

      <fieldset>
        <legend className="label">
          Photos <span className="font-normal text-steel">(optional, up to {MAX_FILES})</span>
        </legend>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          {previews.map((p, i) => (
            <div key={p.url} className="relative aspect-square overflow-hidden rounded-md border border-line bg-white">
              <img src={p.url} alt={`Attachment ${i + 1}`} className="h-full w-full object-cover" />
              <button
                type="button"
                onClick={() => setFiles((prev) => prev.filter((_, j) => j !== i))}
                className="absolute right-1 top-1 rounded bg-ink px-2 py-0.5 text-xs font-bold text-white"
                aria-label={`Remove attachment ${i + 1}`}
              >
                Remove
              </button>
            </div>
          ))}
          {files.length < MAX_FILES && (
            <label className="flex aspect-square cursor-pointer flex-col items-center justify-center rounded-md border-2 border-dashed border-steel/50 bg-white px-2 text-center text-sm font-semibold text-ink hover:border-ink focus-within:outline focus-within:outline-[3px] focus-within:outline-sky">
              Add photo
              <span className="mt-1 text-xs font-normal text-steel">JPEG, PNG or WebP · max {MAX_MB} MB</span>
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp"
                capture="environment"
                multiple
                onChange={addFiles}
                className="sr-only"
              />
            </label>
          )}
        </div>
      </fieldset>

      <fieldset>
        <legend className="label">What is the problem?</legend>
        <div className="flex flex-wrap gap-2">
          {(meta?.categories || []).map((c) => (
            <button
              key={c.id}
              type="button"
              aria-pressed={category === c.id}
              onClick={() => setCategory(c.id)}
              className={`rounded-md border px-3.5 py-2 text-sm font-semibold ${
                category === c.id ? 'border-ink bg-ink text-white' : 'border-line bg-white text-ink hover:border-ink'
              }`}
            >
              {c.label}
            </button>
          ))}
        </div>
      </fieldset>

      <div className="space-y-4">
        <div>
          <label className="label" htmlFor="title">Title</label>
          <input
            id="title"
            className="field"
            value={title}
            maxLength={120}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Deep pothole near the bus stop"
          />
        </div>
        <div>
          <label className="label" htmlFor="desc">
            Details <span className="font-normal text-steel">(optional)</span>
          </label>
          <textarea
            id="desc"
            rows={3}
            className="field"
            value={description}
            maxLength={2000}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="How long has it been there? Is it blocking traffic or access?"
          />
        </div>
      </div>

      <fieldset>
        <legend className="label">Where is it?</legend>
        <div className="mb-3 flex flex-wrap items-center gap-3">
          <button type="button" className="btn-dark" onClick={useMyLocation} disabled={locating}>
            {locating ? 'Finding you…' : position ? 'Update from my location' : 'Use my location'}
          </button>
          {position && (
            <span className="text-xs tabular-nums text-steel">
              {position.lat.toFixed(5)}, {position.lng.toFixed(5)}
            </span>
          )}
        </div>
        <LocationMap position={position} onChange={setPosition} />
        <p className="hint">
          {position ? 'Drag the pin or tap the map to adjust it.' : 'Tap the map to drop a pin.'}
        </p>
        <div className="mt-3">
          <label className="label" htmlFor="addr">
            Landmark or address <span className="font-normal text-steel">(optional)</span>
          </label>
          <input
            id="addr"
            className="field"
            value={address}
            maxLength={255}
            onChange={(e) => setAddress(e.target.value)}
            placeholder="Opposite the main market gate"
          />
        </div>
      </fieldset>

      {error && (
        <p role="alert" className="rounded-md bg-[#F8E1DD] px-3 py-2 text-sm font-medium text-brick">
          {error}
        </p>
      )}

      <button className="btn-primary w-full sm:w-auto sm:px-8" disabled={busy}>
        {busy ? 'Sending report…' : 'Send report'}
      </button>
    </form>
  );
}
