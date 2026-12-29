import { useEffect, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { sistemaApi } from '../api/endpoints';

export interface ServerClockState {
  nowDate: Date;
  formattedTime: string;
  formattedDate: string;
  formattedDateLong: string;
  isoDate: string;
  timezone: string;
  esFestivoHoy: boolean;
  nombreFestivoHoy: string | null;
  synced: boolean;
}

const DATE_LONG_FMT = new Intl.DateTimeFormat('es-CO', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  year: 'numeric',
  timeZone: 'America/Bogota',
});

function pad(n: number): string {
  return String(n).padStart(2, '0');
}

function formatInBogota(date: Date) {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'America/Bogota',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  }).formatToParts(date);

  const get = (t: string) => parts.find((p) => p.type === t)?.value ?? '00';
  const day = get('day');
  const month = get('month');
  const year = get('year');
  const hour = get('hour');
  const minute = get('minute');
  const second = get('second');
  const longRaw = DATE_LONG_FMT.format(date);
  const formattedDateLong = longRaw.charAt(0).toUpperCase() + longRaw.slice(1);

  return {
    formattedDate: `${day}/${month}/${year}`,
    formattedTime: `${hour}:${minute}:${second}`,
    isoDate: `${year}-${month}-${day}`,
    formattedDateLong,
  };
}

export function formatTimestampExact(iso: string | null | undefined): string {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  const f = formatInBogota(d);
  return `${f.formattedDate} ${f.formattedTime}`;
}

export function formatShortDate(isoDate: string | null | undefined): string {
  if (!isoDate) return '—';
  const parts = isoDate.split('-');
  if (parts.length !== 3) return isoDate;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

export function formatMinutesDuration(minutes: number): string {
  if (!minutes || minutes <= 0) return '—';
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return `${h}h ${pad(m)}m`;
}

export function useServerClock(enabled = true): ServerClockState {
  const [offsetMs, setOffsetMs] = useState(0);
  const [tick, setTick] = useState(() => Date.now());

  const { data } = useQuery({
    queryKey: ['sistema', 'hora-oficial'],
    queryFn: sistemaApi.horaOficial,
    enabled,
    staleTime: 5 * 60_000,
    refetchInterval: 5 * 60_000,
    retry: 1,
  });

  useEffect(() => {
    if (data?.fechaHoraServidor) {
      const serverMs = new Date(data.fechaHoraServidor).getTime();
      if (!Number.isNaN(serverMs)) {
        setOffsetMs(serverMs - Date.now());
      }
    }
  }, [data?.fechaHoraServidor]);

  useEffect(() => {
    const id = window.setInterval(() => setTick(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, []);

  const nowDate = new Date(tick + offsetMs);
  const formatted = formatInBogota(nowDate);

  return {
    nowDate,
    ...formatted,
    timezone: data?.zonaHoraria ?? 'America/Bogota',
    esFestivoHoy: data?.esFestivoHoy ?? false,
    nombreFestivoHoy: data?.nombreFestivoHoy ?? null,
    synced: Boolean(data),
  };
}
