import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

const API = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';
const basic = (email, password) => {
  const bytes = new TextEncoder().encode(`${email}:${password}`);
  return `Basic ${btoa(Array.from(bytes, byte => String.fromCharCode(byte)).join(''))}`;
};
const dateTime = value => new Date(value).toLocaleString([], { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' });
const duration = (start, end) => Math.max(0, (new Date(end) - new Date(start)) / 3_600_000);
const localDateTime = offset => { const date = new Date(Date.now() + offset); return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16); };

function App() {
  const [auth, setAuth] = useState('');
  const [account, setAccount] = useState(null);
  const [organizationId, setOrganizationId] = useState('');
  const [resources, setResources] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [waitingRequests, setWaitingRequests] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [credentials, setCredentials] = useState({ email: '', password: '', displayName: '', organizationName: '' });
  const [registering, setRegistering] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [bookingResource, setBookingResource] = useState(null);
  const [creatingResource, setCreatingResource] = useState(false);
  const [pendingWait, setPendingWait] = useState(null);

  const api = useCallback(async (path, options = {}, authValue = auth) => {
    const response = await fetch(`${API}${path}`, {
      ...options,
      headers: { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...(authValue ? { Authorization: authValue } : {}), ...options.headers },
    });
    const body = response.status === 204 ? null : await response.json().catch(() => null);
    if (!response.ok) throw new Error(body?.message ?? `Request failed (${response.status})`);
    return body;
  }, [auth]);

  const load = useCallback(async (orgId, authValue = auth) => {
    const [resourcePage, reservationPage] = await Promise.all([
      api(`/api/v1/organizations/${orgId}/resources?size=100`, {}, authValue),
      api(`/api/v1/organizations/${orgId}/reservations?size=100`, {}, authValue),
    ]);
    setResources(resourcePage.content ?? []);
    setReservations(reservationPage.content ?? []);
    const [queuePage, notificationPage] = await Promise.all([
      api(`/api/v1/organizations/${orgId}/waiting-list?size=100`, {}, authValue),
      api(`/api/v1/organizations/${orgId}/notifications?size=100`, {}, authValue),
    ]);
    setWaitingRequests(queuePage.content ?? []);
    setNotifications(notificationPage.content ?? []);
  }, [api, auth]);

  useEffect(() => {
    if (!auth || !organizationId) return undefined;
    let live = true;
    Promise.all([
      api('/api/v1/auth/me'),
      api(`/api/v1/organizations/${organizationId}/resources?size=100`),
      api(`/api/v1/organizations/${organizationId}/reservations?size=100`),
      api(`/api/v1/organizations/${organizationId}/waiting-list?size=100`),
      api(`/api/v1/organizations/${organizationId}/notifications?size=100`),
    ]).then(([current, resourcePage, reservationPage, queuePage, notificationPage]) => {
      if (!live) return;
      setAccount(current);
      setResources(resourcePage.content ?? []);
      setReservations(reservationPage.content ?? []);
      setWaitingRequests(queuePage.content ?? []);
      setNotifications(notificationPage.content ?? []);
      setError('');
    }).catch(reason => { if (live) { setError(reason.message); setAuth(''); setAccount(null); } });
    return () => { live = false; };
  }, [auth, organizationId]);

  const organizations = account?.organizations ?? [];
  const isAdmin = organizations.find(item => item.id === organizationId)?.role === 'ADMIN';
  const upcoming = useMemo(() => reservations.filter(item => item.status === 'CONFIRMED' && new Date(item.endsAt) > new Date()).sort((a, b) => a.startsAt.localeCompare(b.startsAt)), [reservations]);
  const hours = upcoming.reduce((sum, item) => sum + duration(item.startsAt, item.endsAt), 0);

  async function submitAccount(event) {
    event.preventDefault(); setBusy(true); setError(''); setNotice('');
    const credential = basic(credentials.email.trim(), credentials.password);
    try {
      if (registering) {
        const created = await api('/api/v1/auth/register', { method: 'POST', body: JSON.stringify(credentials) }, '');
        const current = await api('/api/v1/auth/me', {}, credential);
        setAccount(current); setOrganizationId(created.organizationId); setAuth(credential); setCredentials(value => ({ ...value, password: '' }));
      } else {
        const current = await api('/api/v1/auth/me', {}, credential);
        setAccount(current); setAuth(credential); setCredentials(value => ({ ...value, password: '' })); setOrganizationId(current.organizations?.[0]?.id ?? '');
        if (!current.organizations?.length) setNotice('Your account is not a member of an organization yet.');
      }
    } catch (reason) { setError(reason.message); }
    finally { setBusy(false); }
  }

  async function submitBooking(event) {
    event.preventDefault(); if (!bookingResource) return;
    const form = new FormData(event.currentTarget);
    setBusy(true); setError(''); setNotice('');
    const request = { resourceId: bookingResource.id, startsAt: new Date(form.get('startsAt')).toISOString(), endsAt: new Date(form.get('endsAt')).toISOString() };
    try {
      await api(`/api/v1/organizations/${organizationId}/reservations`, {
        method: 'POST', headers: { 'Idempotency-Key': crypto.randomUUID() },
        body: JSON.stringify(request),
      });
      await load(organizationId); setBookingResource(null); setPendingWait(null); setNotice('Reservation confirmed.');
    } catch (reason) { setError(reason.message); if (reason.message.toLowerCase().includes('already reserved')) setPendingWait(request); }
    finally { setBusy(false); }
  }

  async function joinWaitingList() {
    if (!pendingWait) return;
    setBusy(true); setError('');
    try {
      await api(`/api/v1/organizations/${organizationId}/waiting-list`, { method: 'POST', body: JSON.stringify(pendingWait) });
      await load(organizationId); setBookingResource(null); setPendingWait(null); setNotice('Added to the waiting list. We’ll notify you when the slot opens.');
    } catch (reason) { setError(reason.message); }
    finally { setBusy(false); }
  }

  async function respondToOffer(item, action) {
    setBusy(true); setError('');
    try {
      await api(`/api/v1/organizations/${organizationId}/waiting-list/${item.request.id}/${action}`, { method: 'POST' });
      await load(organizationId); setNotice(action === 'accept' ? 'Offer accepted; reservation confirmed.' : 'Offer declined.');
    } catch (reason) { setError(reason.message); }
    finally { setBusy(false); }
  }

  async function cancelReservation(reservation) {
    setBusy(true); setError(''); setNotice('');
    try {
      await api(`/api/v1/organizations/${organizationId}/reservations/${reservation.id}`, { method: 'DELETE' });
      await load(organizationId); setNotice('Reservation cancelled.');
    } catch (reason) { setError(reason.message); }
    finally { setBusy(false); }
  }

  async function submitResource(event) {
    event.preventDefault(); setBusy(true); setError(''); setNotice('');
    const form = new FormData(event.currentTarget);
    try {
      await api(`/api/v1/organizations/${organizationId}/resources`, {
        method: 'POST', body: JSON.stringify({ name: form.get('name'), category: form.get('category'), capacity: Number(form.get('capacity')) }),
      });
      await load(organizationId); setCreatingResource(false); setNotice('Resource created.');
    } catch (reason) { setError(reason.message); }
    finally { setBusy(false); }
  }

  if (!auth || !account) return <main className="auth-page"><section className="auth-card">
    <div className="brand auth-brand"><span className="brand-mark">F</span> fairqueue</div>
    <div className="eyebrow">RESOURCE ACCESS, MADE FAIR</div>
    <h1>{registering ? 'Create your workspace' : 'Welcome back'}</h1>
    <p>{registering ? 'Start an organization and invite your team as membership tools become available.' : 'Sign in to manage your resource reservations.'}</p>
    <form onSubmit={submitAccount} className="auth-form">
      {registering && <><label>Your name<input required maxLength="160" value={credentials.displayName} onChange={e => setCredentials({ ...credentials, displayName: e.target.value })} /></label><label>Organization<input required maxLength="160" value={credentials.organizationName} onChange={e => setCredentials({ ...credentials, organizationName: e.target.value })} /></label></>}
      <label>Email<input required type="email" autoComplete="email" value={credentials.email} onChange={e => setCredentials({ ...credentials, email: e.target.value })} /></label>
      <label>Password<input required type="password" minLength="12" maxLength="64" autoComplete={registering ? 'new-password' : 'current-password'} value={credentials.password} onChange={e => setCredentials({ ...credentials, password: e.target.value })} /></label>
      {error && <div className="feedback error" role="alert">{error}</div>}{notice && <div className="feedback" role="status">{notice}</div>}
      <button className="primary auth-submit" disabled={busy}>{busy ? 'Please wait…' : registering ? 'Create account' : 'Sign in'}</button>
    </form>
    <button className="link auth-toggle" onClick={() => { setRegistering(!registering); setError(''); }}>{registering ? 'Already have an account? Sign in' : 'New to FairQueue? Create an account'}</button>
    <small className="auth-foot">Your credentials stay in memory for this session and are sent to the API over HTTP Basic.</small>
  </section></main>;

  return <main className="shell">
    <aside className="sidebar"><div className="brand"><span className="brand-mark">F</span> fairqueue</div><div className="org">{organizations.find(item => item.id === organizationId)?.name?.toUpperCase() ?? 'YOUR ORGANIZATION'} <span>⌄</span></div>
      {organizations.length > 1 && <select className="org-select" aria-label="Organization" value={organizationId} onChange={event => setOrganizationId(event.target.value)}>{organizations.map(org => <option key={org.id} value={org.id}>{org.name}</option>)}</select>}
      <nav><a className="active">▦ <span>Overview</span></a><a href="#resources">▣ <span>Resources</span></a><a href="#reservations">◷ <span>My reservations</span></a><a href="#waiting-list">⇄ <span>Waiting list</span></a><a className="disabled-nav" title="Analytics is part of a later milestone">⌁ <span>Analytics</span></a></nav>
      <button className="profile profile-button" onClick={() => { setAuth(''); setAccount(null); setResources([]); setReservations([]); }}><div className="avatar">{(account.displayName || account.email).split(/\s+/).map(word => word[0]).join('').slice(0, 2).toUpperCase()}</div><div><strong>{account.displayName}</strong><small>{account.email}</small></div><span className="dots">↪</span></button>
    </aside>
    <section className="content"><header><div><div className="eyebrow">FAIRQUEUE WORKSPACE</div><h1>Good day, {account.displayName.split(' ')[0]}</h1><p>Here’s what’s happening with your reservations.</p></div><div className="header-actions">{isAdmin && <button className="secondary" onClick={() => setCreatingResource(true)}>＋ Resource</button>}<button className="primary" onClick={() => setBookingResource(resources[0] ?? null)} disabled={!resources.length}>＋ &nbsp;New reservation</button></div></header>
      {error && <div className="feedback error" role="alert">{error}</div>}{notice && <div className="feedback" role="status">{notice}</div>}
      <div className="stats"><article><span>UPCOMING</span><b>{String(upcoming.length).padStart(2, '0')}</b><small>Confirmed reservations</small><i>◷</i></article><article><span>AVAILABLE RESOURCES</span><b>{String(resources.length).padStart(2, '0')}</b><small>In this organization</small><i className="orange">▣</i></article><article><span>HOURS RESERVED</span><b>{hours.toFixed(1)} <em>hrs</em></b><small>Upcoming reservations</small><i>↗</i></article></div>
      <div className="columns"><section className="panel reservations" id="reservations"><div className="panel-heading"><div><h2>Upcoming reservations</h2><p>Live data from your organization</p></div></div>
        {upcoming.length ? upcoming.map(item => {
          const resource = resources.find(entry => entry.id === item.resourceId);
          return <div className="reservation" key={item.id}><div className="date"><b>{new Date(item.startsAt).getDate()}</b><small>{new Date(item.startsAt).toLocaleString([], { month: 'short' }).toUpperCase()}</small></div><div className="res-info"><strong>{resource?.name ?? 'Resource'}</strong><small>{resource?.category ?? 'Resource'} · {item.status.toLowerCase()}</small></div><div className="time"><b>{dateTime(item.startsAt).split(', ').at(-1)}</b><small>{duration(item.startsAt, item.endsAt).toFixed(1)} hours</small></div><button className="cancel" disabled={busy} onClick={() => cancelReservation(item)}>Cancel</button></div>;
        }) : <div className="empty-state">No upcoming reservations. Choose an available resource to get started.</div>}
      </section>
      <section className="panel activity" id="resources"><div className="panel-heading"><div><h2>Available resources</h2><p>Active resources in your workspace</p></div></div>
        {resources.length ? resources.slice(0, 6).map(resource => <div className="feed" key={resource.id}><span className="feed-icon mint">▣</span><div className="resource-row"><strong>{resource.name}</strong><small>{resource.category} · capacity {resource.capacity}</small></div><button className="link" onClick={() => setBookingResource(resource)}>Reserve</button></div>) : <div className="empty-state">No active resources are set up yet.</div>}
      </section></div>
      <div className="columns"><section className="panel" id="waiting-list"><div className="panel-heading"><div><h2>Waiting list</h2><p>Fairness-ranked requests and active offers</p></div></div>
        {waitingRequests.length ? waitingRequests.map(item => { const request = item.request; const resource = resources.find(entry => entry.id === request.resourceId); return <div className="feed" key={request.id}><span className="feed-icon mint">⇄</span><div className="resource-row"><strong>{resource?.name ?? 'Resource'} · {request.status.toLowerCase()}</strong><small>{dateTime(request.startsAt)} · queue position {item.position}</small></div>{request.status === 'OFFERED' && <><button className="link" disabled={busy} onClick={() => respondToOffer(item, 'accept')}>Accept</button><button className="link" disabled={busy} onClick={() => respondToOffer(item, 'decline')}>Decline</button></>}</div>; }) : <div className="empty-state">No waiting requests yet. Join when a requested time is full.</div>}
      </section><section className="panel"><div className="panel-heading"><div><h2>Notifications</h2><p>Recent reservation updates</p></div></div>
        {notifications.length ? notifications.slice(0, 8).map(item => <div className="feed" key={item.id}><span className="feed-icon mint">•</span><div className="resource-row"><strong>{item.title}</strong><small>{item.message}</small></div></div>) : <div className="empty-state">No notifications yet.</div>}
      </section></div>
      <section className="banner"><div className="spark">✳</div><div><strong>Fair access, built into every allocation.</strong><p>Reservation conflicts are checked in PostgreSQL when your request is saved.</p></div><span className="live-status"><i></i> API connected</span></section>
      <footer>FAIRQUEUE <span>·</span> RESOURCE ACCESS, MADE FAIR <span className="foot-right">Connected as {account.email}</span></footer>
    </section>
    {bookingResource && <div className="modal-backdrop" role="presentation" onMouseDown={event => { if (event.target === event.currentTarget) { setBookingResource(null); setPendingWait(null); } }}><section className="booking-modal" role="dialog" aria-modal="true" aria-labelledby="booking-title"><button className="modal-close" aria-label="Close" onClick={() => { setBookingResource(null); setPendingWait(null); }}>×</button><div className="eyebrow">NEW RESERVATION</div><h2 id="booking-title">{bookingResource.name}</h2><p>{bookingResource.category} · capacity {bookingResource.capacity}</p><form onSubmit={submitBooking} className="auth-form"><label>Starts<input required type="datetime-local" name="startsAt" min={localDateTime(60_000)} defaultValue={localDateTime(3_600_000)} /></label><label>Ends<input required type="datetime-local" name="endsAt" defaultValue={localDateTime(7_200_000)} /></label>{error && <div className="feedback error" role="alert">{error}</div>}<button className="primary auth-submit" disabled={busy}>{busy ? 'Saving…' : 'Confirm reservation'}</button>{pendingWait && <button type="button" className="secondary auth-submit" disabled={busy} onClick={joinWaitingList}>Join waiting list instead</button>}</form></section></div>}
    {creatingResource && <div className="modal-backdrop" role="presentation" onMouseDown={event => { if (event.target === event.currentTarget) setCreatingResource(false); }}><section className="booking-modal" role="dialog" aria-modal="true" aria-labelledby="resource-title"><button className="modal-close" aria-label="Close" onClick={() => setCreatingResource(false)}>×</button><div className="eyebrow">RESOURCE MANAGEMENT</div><h2 id="resource-title">Add a resource</h2><form onSubmit={submitResource} className="auth-form"><label>Name<input required maxLength="160" name="name" /></label><label>Category<input required maxLength="80" name="category" placeholder="Lab, equipment, meeting room" /></label><label>Capacity<input required type="number" min="1" name="capacity" defaultValue="1" /></label>{error && <div className="feedback error" role="alert">{error}</div>}<button className="primary auth-submit" disabled={busy}>{busy ? 'Saving…' : 'Create resource'}</button></form></section></div>}
  </main>;
}

createRoot(document.getElementById('root')).render(<App />);
