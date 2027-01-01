import React from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

function App() {
  return <main className="shell">
    <aside className="sidebar"><div className="brand"><span className="brand-mark">F</span> fairqueue</div><div className="org">NORTHSTAR UNIVERSITY <span>⌄</span></div>
      <nav><a className="active">▦ <span>Overview</span></a><a>▣ <span>Resources</span></a><a>◷ <span>My reservations</span></a><a>⇄ <span>Waiting list</span></a><a>⌁ <span>Analytics</span></a></nav>
      <div className="profile"><div className="avatar">JD</div><div><strong>Jordan Davis</strong><small>Student · Engineering</small></div><span className="dots">···</span></div>
    </aside>
    <section className="content"><header><div><div className="eyebrow">MONDAY, JANUARY 12, 2027</div><h1>Good morning, Jordan <span>✳</span></h1><p>Here’s what’s happening with your reservations today.</p></div><button className="primary">＋ &nbsp;New reservation</button></header>
      <div className="stats"><article><span>UPCOMING</span><b>03</b><small>Across 2 resource types</small><i>↗</i></article><article><span>WAITING LIST</span><b>02</b><small>1 request needs attention</small><i className="orange">◷</i></article><article><span>THIS MONTH</span><b>12.5 <em>hrs</em></b><small>Resource time allocated</small><i>↗</i></article></div>
      <div className="columns"><section className="panel reservations"><div className="panel-heading"><div><h2>Upcoming reservations</h2><p>Your confirmed bookings</p></div><button className="link">View all&nbsp; →</button></div>
        <div className="reservation"><div className="date"><b>14</b><small>JAN</small></div><div className="res-info"><strong>Computer Lab 204</strong><small>Engineering · Lab facilities</small></div><div className="time"><b>9:00 AM</b><small>2 hours</small></div><div className="state">Confirmed</div></div>
        <div className="reservation"><div className="date"><b>15</b><small>JAN</small></div><div className="res-info"><strong>Robotics Kit · Set B</strong><small>Engineering · Equipment</small></div><div className="time"><b>1:30 PM</b><small>3 hours</small></div><div className="state">Confirmed</div></div>
        <div className="reservation"><div className="date"><b>19</b><small>JAN</small></div><div className="res-info"><strong>Innovation Hub · Room 3</strong><small>Shared spaces · Meeting room</small></div><div className="time"><b>10:00 AM</b><small>1 hour</small></div><div className="state">Confirmed</div></div>
      </section><section className="panel activity"><div className="panel-heading"><div><h2>Request activity</h2><p>Recent updates</p></div><button className="more">···</button></div>
        <div className="feed"><span className="feed-icon mint">✓</span><div><strong>Reservation confirmed</strong><small>Computer Lab 204 · Jan 14</small><time>2h ago</time></div></div>
        <div className="feed"><span className="feed-icon amber">◷</span><div><strong>Moved up to #2 in queue</strong><small>Oscilloscope · EE Lab</small><time>Yesterday</time></div></div>
        <div className="feed"><span className="feed-icon blue">＋</span><div><strong>Request submitted</strong><small>Robotics Kit · Set B</small><time>Jan 9</time></div></div>
      </section></div>
      <section className="banner"><div className="spark">✳</div><div><strong>Fair access, built into every allocation.</strong><p>Your requests are prioritized by need, eligibility, and how long you’ve been waiting.</p></div><button>How fairness works&nbsp; ↗</button></section>
      <footer>FAIRQUEUE <span>·</span> RESOURCE ACCESS, MADE FAIR <span className="foot-right">System operational <i></i></span></footer>
    </section>
  </main>
}

createRoot(document.getElementById('root')).render(<App />);
