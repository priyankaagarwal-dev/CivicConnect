import { useEffect, useState } from 'react';
import { metaService } from '../services/metaService.js';

let cache = null;
let inflight = null;

function loadMeta() {
  if (cache) return Promise.resolve(cache);
  if (!inflight) {
    inflight = metaService
      .getMeta()
      .then((data) => {
        cache = data;
        return data;
      })
      .finally(() => {
        inflight = null;
      });
  }
  return inflight;
}

export function useMeta() {
  const [meta, setMeta] = useState(cache);
  const [metaError, setMetaError] = useState('');

  useEffect(() => {
    if (cache) return;
    let active = true;
    loadMeta()
      .then((data) => {
        if (active) setMeta(data);
      })
      .catch((err) => {
        if (active) setMetaError(err.message);
      });
    return () => {
      active = false;
    };
  }, []);

  const categoryLabel = (id) => meta?.categories.find((c) => c.id === id)?.label ?? id;
  const statusLabel = (id) => meta?.statuses.find((s) => s.id === id)?.label ?? id;
  return { meta, metaError, categoryLabel, statusLabel };
}

export const STATUS_STYLE = {
  SUBMITTED: { text: 'text-steel', bg: 'bg-[#E6EAF0]', dot: 'bg-steel' },
  UNDER_REVIEW: { text: 'text-sky', bg: 'bg-[#E2ECF8]', dot: 'bg-sky' },
  IN_PROGRESS: { text: 'text-signal-deep', bg: 'bg-[#FFF1C2]', dot: 'bg-signal' },
  RESOLVED: { text: 'text-teal', bg: 'bg-[#DDF1EB]', dot: 'bg-teal' },
  REJECTED: { text: 'text-brick', bg: 'bg-[#F8E1DD]', dot: 'bg-brick' },
};

export const formatDate = (iso) =>
  iso ? new Date(iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' }) : '';

export const formatDateTime = (iso) =>
  iso
    ? new Date(iso).toLocaleString(undefined, { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' })
    : '';

export function timeAgo(iso) {
  if (!iso) return '';
  const mins = Math.round((Date.now() - new Date(iso).getTime()) / 60000);
  if (mins < 60) return `${Math.max(mins, 1)} min ago`;
  const hrs = Math.round(mins / 60);
  if (hrs < 48) return `${hrs} hr ago`;
  return `${Math.round(hrs / 24)} days ago`;
}
