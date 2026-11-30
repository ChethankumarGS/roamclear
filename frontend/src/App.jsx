import { useEffect, useMemo, useState } from 'react'

// Data source: when VITE_API_URL is set (backend reachable) the portal reads the
// Spring Boot REST API live. Otherwise it falls back to /demo/*.json, which are
// snapshots produced by the Java engine (EngineDemo) over the bundled sample feed,
// and the banner says so.
const API = import.meta.env.VITE_API_URL || null

const TYPE_STYLE = {
  AMOUNT_MISMATCH: 'badge amber',
  UNKNOWN_RECORD: 'badge red',
  DUPLICATE_RECORD: 'badge purple',
  UNRATED: 'badge gray',
}

function eur(n) {
  return Number(n).toLocaleString('en-IE', { style: 'currency', currency: 'EUR' })
}

export default function App() {
  const [summary, setSummary] = useState(null)
  const [discrepancies, setDiscrepancies] = useState(null)
  const [cdrs, setCdrs] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    const urls = API
      ? { s: `${API}/api/settlements`, d: `${API}/api/discrepancies`, c: `${API}/api/cdrs` }
      : { s: '/demo/summary.json', d: '/demo/discrepancies.json', c: '/demo/cdrs.json' }
    Promise.all([fetch(urls.s), fetch(urls.d), fetch(urls.c)])
      .then(async ([rs, rd, rc]) => {
        if (!rs.ok || !rd.ok || !rc.ok) throw new Error('data fetch failed')
        setSummary(await rs.json())
        const disc = await rd.json()
        setDiscrepancies(disc)
        setCdrs(await rc.json())
      })
      .catch((e) => setError(String(e)))
  }, [])

  const stats = useMemo(() => {
    if (!summary || !cdrs) return null
    const totalEur = summary.reduce((a, s) => a + Number(s.totalEur), 0)
    const records = summary.reduce((a, s) => a + Number(s.records), 0)
    const unrated = summary.reduce((a, s) => a + Number(s.unrated), 0)
    return { totalEur, records, unrated, openDisc: (discrepancies || []).length }
  }, [summary, cdrs, discrepancies])

  if (error) return <main className="wrap"><p className="error">Could not load data: {error}</p></main>
  if (!stats) return <main className="wrap"><p className="loading">Loading…</p></main>

  return (
    <main className="wrap">
      <header>
        <h1>RoamClear</h1>
        <p className="sub">Inter-carrier CDR usage &amp; settlement analytics</p>
        {!API && (
          <p className="demo-banner">
            Demo mode: showing the Java engine's output on the bundled sample feed
            (164 CDRs, 3 visited carriers, Sep 2026). No live backend connected.
          </p>
        )}
      </header>

      <section className="cards">
        <div className="card"><span className="num">{stats.records}</span><span className="lbl">CDRs rated</span></div>
        <div className="card"><span className="num">{eur(stats.totalEur)}</span><span className="lbl">Rated value</span></div>
        <div className="card"><span className="num warn">{stats.openDisc}</span><span className="lbl">Discrepancies flagged</span></div>
        <div className="card"><span className="num">{stats.unrated}</span><span className="lbl">Unrated records</span></div>
      </section>

      <section>
        <h2>Settlement position by carrier pair</h2>
        <table>
          <thead>
            <tr><th>Home</th><th>Visited</th><th>Month</th><th className="r">Records</th><th className="r">Unrated</th><th className="r">Total</th></tr>
          </thead>
          <tbody>
            {summary.map((s) => (
              <tr key={s.homeCarrier + s.visitedCarrier + s.month}>
                <td>{s.homeCarrier}</td><td>{s.visitedCarrier}</td><td>{s.month}</td>
                <td className="r">{s.records}</td><td className="r">{s.unrated}</td><td className="r">{eur(s.totalEur)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section>
        <h2>Discrepancies</h2>
        {discrepancies.length === 0 ? <p>None flagged.</p> : (
          <table>
            <thead>
              <tr><th>Type</th><th>Record</th><th className="r">Rated</th><th className="r">Billed</th><th>Note</th></tr>
            </thead>
            <tbody>
              {discrepancies.map((d, i) => (
                <tr key={d.recordId + d.type + i}>
                  <td><span className={TYPE_STYLE[d.type] || 'badge'}>{d.type.replace(/_/g, ' ')}</span></td>
                  <td className="mono">{d.recordId}</td>
                  <td className="r">{eur(d.expectedEur)}</td>
                  <td className="r">{eur(d.actualEur)}</td>
                  <td className="note">{d.note}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section>
        <h2>Rated CDRs <span className="muted">(first 50)</span></h2>
        <table>
          <thead>
            <tr><th>Record</th><th>Visited</th><th>Service</th><th>Time</th><th className="r">Duration s</th><th className="r">Volume KB</th><th className="r">Rated</th></tr>
          </thead>
          <tbody>
            {cdrs.slice(0, 50).map((c, i) => (
              <tr key={c.recordId + i}>
                <td className="mono">{c.recordId}</td>
                <td>{c.visitedCarrier}</td>
                <td>{c.service}</td>
                <td className="muted">{c.ts}</td>
                <td className="r">{c.durationSec}</td>
                <td className="r">{c.volumeKb}</td>
                <td className="r">{c.rated === false || c.rated === 'false' ? <span className="badge gray">unrated</span> : eur(c.amountEur)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <footer>
        <p>
          Rated by the RoamClear Java engine (started-minute / per-message / started-MB interconnect tariffs).
          Reconciliation flags amount mismatches, unknown statement records, duplicates and unrated usage.
          Source: github.com/ChethankumarGS/roamclear
        </p>
      </footer>
    </main>
  )
}
