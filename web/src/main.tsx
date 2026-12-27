import { useState, useEffect, useRef, type FormEvent } from "react";
import { createRoot } from "react-dom/client";
import {
  MapPin,
  Zap,
  ArrowUpRight,
  PlugZap,
  Clock3,
  X,
  Square,
  ChevronRight,
  ReceiptText,
  RotateCw,
  CarFront,
  Printer,
} from "lucide-react";
import "./style.css";

type Booking = {
  id: number;
  charger: number;
  vehicle: string;
  powerKw: number;
  minutes: number;
  rate: number;
  energyKwh: number;
  billPaise: number;
  created: string;
  status: "RESERVED" | "CHARGING" | "COMPLETED" | "CANCELLED";
};
type Station = { powerKw: number[]; rate: number; bookings: Booking[]; demo?: boolean };
const storageKey = "chargegrid.demo.v1";
const labels = {
  RESERVED: "Reserved",
  CHARGING: "Charging",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
  FREE: "Available",
};
function money(paise: number) {
  return "₹" + (paise / 100).toFixed(2);
}
function date(s: string) {
  return new Date(s).toLocaleString("en-GB", {
    day: "numeric",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function App() {
  const [site, update] = useState<Station>({ powerKw: [], rate: 0, bookings: [] });
  const [charger, choose] = useState(0);
  const [bill, view] = useState<Booking>();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const bookingDialog = useRef<HTMLDialogElement>(null);
  const billDialog = useRef<HTMLDialogElement>(null);
  async function load() {
    try {
      const seed: Station = await fetch("/api/bookings").then((r) => r.json());
      const saved = seed.demo && localStorage.getItem(storageKey);
      update(saved ? { ...seed, bookings: JSON.parse(saved) } : seed);
      setError("");
    } catch {
      setError("Could not load chargers. Check the Java server and refresh.");
    }
  }
  useEffect(() => {
    load();
  }, []);
  const active = site.bookings.filter((b) => b.status === "RESERVED" || b.status === "CHARGING");
  const history = site.bookings.filter((b) => b.status === "COMPLETED" || b.status === "CANCELLED");
  function showBill(b: Booking) {
    view(b);
    billDialog.current?.showModal();
  }
  async function send(path: string, body = {}) {
    if (busy) return;
    setBusy(true);
    try {
      const r = await fetch("/api/bookings" + path, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(site.demo ? { ...body, active } : body),
      });
      const result = await r.json();
      if (!r.ok) {
        setError(result.error || "Check the details and try again.");
        return;
      }
      if (site.demo) {
        result.id ??= (site.bookings[0]?.id ?? 0) + 1;
        const bookings = [result, ...site.bookings.filter((b) => b.id !== result.id)].sort(
          (a, b) => b.id - a.id,
        );
        const recent = bookings
          .filter((b) => b.status === "CANCELLED" || b.status === "COMPLETED")
          .slice(0, 100);
        const snapshot = bookings.filter(
          (b) => b.status === "RESERVED" || b.status === "CHARGING" || recent.includes(b),
        );
        localStorage.setItem(storageKey, JSON.stringify(snapshot));
        update({ ...site, bookings: snapshot });
      } else {
        await load();
      }
      bookingDialog.current?.close();
      if (result.status === "COMPLETED") showBill(result);
    } catch {
      setError("Could not reach the station. Refresh to check your session.");
    } finally {
      setBusy(false);
    }
  }
  function reserve(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    send("", { charger, vehicle: new FormData(e.currentTarget).get("vehicle") });
  }
  function openBooking(port: number) {
    choose(port);
    setError("");
    bookingDialog.current?.querySelector("form")?.reset();
    bookingDialog.current?.showModal();
  }

  return (
    <>
      <header>
        <div className="wrap top">
          <div className="brand">
            <span className="logo">
              <Zap fill="currentColor" />
            </span>
            ChargeGrid
          </div>
          <div className="line">
            <span className="tag demo">Station simulator</span>
            <button aria-label="Refresh station" title="Refresh station" onClick={load}>
              <RotateCw />
            </button>
          </div>
        </div>
      </header>
      <main className="wrap">
        <section className="hero">
          <div>
            <div className="line location">
              <MapPin size={16} />
              Faridabad, Haryana
            </div>
            <h1>Sector 15 charging station</h1>
            <div className="line stats">
              <div>
                <strong>
                  {site.powerKw.length - active.length} / {site.powerKw.length}
                </strong>
                <small>Available</small>
              </div>
              <div>
                <strong>{active.filter((b) => b.status === "CHARGING").length}</strong>
                <small>Charging</small>
              </div>
              <div>
                <strong>
                  ₹{site.rate}
                  <span> / kWh</span>
                </strong>
                <small>Flat rate</small>
              </div>
            </div>
          </div>
          <img src="/station.svg" alt="" />
        </section>
        <div className="row sectionTitle">
          <h2>Chargers</h2>
          <small className="line">
            <Clock3 size={15} />
            Use +15 min to simulate charging time
          </small>
        </div>
        {error && !bookingDialog.current?.open && <div className="error">{error}</div>}
        <section className="chargers">
          {site.powerKw.map((power, i) => {
            const port = i + 1;
            const b = active.find((x) => x.charger === port);
            const status = b?.status || "FREE";
            const change = (action: string) => send("/" + b?.id + "/" + action);
            return (
              <article className="panel" key={port}>
                <div className="row">
                  <span className={"socket " + status}>
                    <PlugZap size={22} />
                  </span>
                  <span className={"tag " + status}>{labels[status]}</span>
                </div>
                <h3>Charger 0{port}</h3>
                <small>
                  {power} kW · {power === 22 ? "AC · Type 2" : "DC · CCS2"}
                </small>
                <div className="middle">
                  {b ? (
                    <>
                      <b className="line plate">
                        <CarFront size={16} />
                        {b.vehicle}
                      </b>
                      {status === "CHARGING" ? (
                        <div className="row">
                          <small>
                            {b.minutes} min · <span>{b.energyKwh} kWh</span>
                          </small>
                          <b>{money(b.billPaise)}</b>
                        </div>
                      ) : (
                        <small>Ready to start charging</small>
                      )}
                    </>
                  ) : (
                    <>
                      <b>Ready to reserve</b>
                      <small>15 min costs {money(power * 0.25 * site.rate * 100)}</small>
                    </>
                  )}
                </div>
                <div className="actions">
                  {!b ? (
                    <button
                      disabled={busy}
                      className="btn primary"
                      onClick={() => openBooking(port)}
                    >
                      Reserve
                      <ArrowUpRight />
                    </button>
                  ) : status === "RESERVED" ? (
                    <>
                      <button
                        disabled={busy}
                        className="btn primary"
                        onClick={() => change("start")}
                      >
                        Start charging
                      </button>
                      <button className="btn" disabled={busy} onClick={() => change("cancel")}>
                        Cancel
                      </button>
                    </>
                  ) : (
                    <>
                      <button
                        className="btn primary"
                        disabled={busy}
                        onClick={() => change("advance")}
                      >
                        +15 min
                      </button>
                      <button className="btn" disabled={busy} onClick={() => change("stop")}>
                        <Square />
                        Stop
                      </button>
                    </>
                  )}
                </div>
              </article>
            );
          })}
        </section>
        <div className="row sectionTitle">
          <h2>Session history</h2>
          <small>
            {history.length} {history.length === 1 ? "session" : "sessions"}
          </small>
        </div>
        <section className="panel history">
          <div className="session headings">
            <span>Vehicle</span>
            <span>Charger</span>
            <span>Duration</span>
            <span>Energy</span>
            <span>Amount</span>
            <span>Receipt</span>
          </div>
          {!history.length && <div className="empty">Finished sessions will appear here.</div>}
          {history.map((b) => (
            <div className="session" key={b.id}>
              <div>
                <b>{b.vehicle}</b>
                <small>{date(b.created)}</small>
              </div>
              <span>0{b.charger}</span>
              <span>{b.minutes} min</span>
              <span>{b.energyKwh} kWh</span>
              <b>{money(b.billPaise)}</b>
              {b.status === "COMPLETED" ? (
                <button onClick={() => showBill(b)}>
                  View bill
                  <ChevronRight />
                </button>
              ) : (
                <small>Cancelled</small>
              )}
            </div>
          ))}
        </section>
        <footer>
          Demo station · No payments are collected.{" "}
          {site.demo && (
            <>
              History is saved in this browser.{" "}
              <button
                onClick={() => {
                  if (confirm("Clear your saved sessions and restore the demo station?")) {
                    localStorage.removeItem(storageKey);
                    location.reload();
                  }
                }}
              >
                Reset demo
              </button>
            </>
          )}
          {site.demo && (
            <>
              {" "}
              ·{" "}
              <a href="https://github.com/techmannih/ChargeGrid" rel="noreferrer" target="_blank">
                Source on GitHub
              </a>
            </>
          )}
        </footer>
      </main>
      <dialog ref={bookingDialog} onClose={() => setError("")}>
        <div className="row">
          <h2>Reserve charger 0{charger}</h2>
          <button aria-label="Close" onClick={() => bookingDialog.current?.close()}>
            <X />
          </button>
        </div>
        <p>
          {site.powerKw[charger - 1]} kW · ₹{site.rate}/kWh ·{" "}
          {site.demo ? "Use a fictional vehicle ID." : "Starts when you connect"}
        </p>
        {error && <div className="error">{error}</div>}
        <form onSubmit={reserve}>
          <label>
            Vehicle ID
            <input name="vehicle" autoFocus required maxLength={24} placeholder="HR 51 AB 1234" />
          </label>
          <button disabled={busy} className="btn primary">
            Confirm reservation
          </button>
        </form>
      </dialog>
      <dialog ref={billDialog} className="receipt">
        <div className="row">
          <h2 className="line">
            <ReceiptText />
            Session bill
          </h2>
          <button aria-label="Close" onClick={() => billDialog.current?.close()}>
            <X />
          </button>
        </div>
        {bill && (
          <>
            <p>ChargeGrid · Sector 15, Faridabad · CG-{bill.id}</p>
            <div className="row">
              Vehicle<b>{bill.vehicle}</b>
            </div>
            <div className="row">
              Charger
              <b>
                0{bill.charger} · {bill.powerKw} kW
              </b>
            </div>
            <div className="row">
              Duration<b>{bill.minutes} min</b>
            </div>
            <div className="row">
              Energy
              <b>
                {bill.energyKwh} kWh × ₹{bill.rate}/kWh
              </b>
            </div>
            <div className="row total">
              Total<strong>{money(bill.billPaise)}</strong>
            </div>
            <p>Simulated bill. No payment due.</p>
            <button className="btn primary" onClick={() => window.print()}>
              <Printer />
              Print bill
            </button>
          </>
        )}
      </dialog>
    </>
  );
}
createRoot(document.getElementById("root")!).render(<App />);
