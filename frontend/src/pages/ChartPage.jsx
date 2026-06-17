import { useEffect, useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { getChart } from "../api";

function getMockedMlSignal(points) {
  if (!points.length) {
    return {
      label: "STAGNANCY",
      confidence: 0,
      reason: "Not enough data to evaluate trend.",
    };
  }

  const windowSize = Math.min(20, points.length);
  const recent = points.slice(-windowSize);
  const first = recent[0].price;
  const last = recent[recent.length - 1].price;
  const momentumPct = ((last - first) / Math.max(first, 1)) * 100;

  const avg =
    recent.reduce((sum, point) => sum + point.price, 0) / Math.max(recent.length, 1);
  const variance =
    recent.reduce((sum, point) => sum + (point.price - avg) ** 2, 0) /
    Math.max(recent.length, 1);
  const volatilityPct = (Math.sqrt(variance) / Math.max(avg, 1)) * 100;

  if (momentumPct > 1.2 && volatilityPct < 2.5) {
    return {
      label: "BUY",
      confidence: Math.min(95, Math.round(65 + momentumPct * 8 - volatilityPct * 4)),
      reason: "Positive momentum with moderate volatility suggests accumulation phase.",
    };
  }

  if (momentumPct < -1.2 && volatilityPct > 1.2) {
    return {
      label: "SELL",
      confidence: Math.min(95, Math.round(62 + Math.abs(momentumPct) * 7 + volatilityPct * 3)),
      reason: "Downward momentum with elevated volatility suggests distribution phase.",
    };
  }

  return {
    label: "STAGNANCY",
    confidence: Math.min(90, Math.round(58 + Math.max(0, 2 - volatilityPct) * 10)),
    reason: "Price action is range-bound and trend strength is currently weak.",
  };
}

export default function ChartPage() {
  const { symbol } = useParams();
  const [points, setPoints] = useState([]);
  const signal = useMemo(() => getMockedMlSignal(points), [points]);

  useEffect(() => {
    getChart(symbol, "1D", "1m")
      .then((data) => setPoints(data.points))
      .catch(() => setPoints([]));
  }, [symbol]);

  return (
    <main className="chart-page">
      <header className="dashboard-header">
        <h1>{symbol} chart</h1>
        <Link to="/">Back to dashboard</Link>
      </header>
      <section className="card ml-signal-card">
        <h2>Speculator AI Assistant</h2>
        <div className="ml-signal-row">
          <span className={`ml-badge ml-${signal.label.toLowerCase()}`}>{signal.label}</span>
          <span>Confidence: {signal.confidence}%</span>
        </div>
        <p>{signal.reason}</p>
      </section>
      <section className="card chart-card">
        <ResponsiveContainer width="100%" height={420}>
          <LineChart data={points}>
            <XAxis dataKey="timestamp" hide />
            <YAxis domain={["auto", "auto"]} />
            <Tooltip />
            <Line type="monotone" dataKey="price" stroke="#2c7be5" dot={false} />
          </LineChart>
        </ResponsiveContainer>
      </section>
    </main>
  );
}
