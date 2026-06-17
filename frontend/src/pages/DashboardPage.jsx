import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import {
  addWatchlistItem,
  createPriceStream,
  getWatchlist,
  logout,
  removeWatchlistItem,
  searchCompanies,
} from "../api";

export default function DashboardPage({ user, onLogout }) {
  const [watchlist, setWatchlist] = useState([]);
  const [search, setSearch] = useState("");
  const [results, setResults] = useState([]);
  const [error, setError] = useState("");
  const [prices, setPrices] = useState({});

  const symbols = useMemo(() => watchlist.map((item) => item.symbol), [watchlist]);

  useEffect(() => {
    getWatchlist()
      .then((data) => setWatchlist(data.items))
      .catch(() => setError("Cannot load watchlist"));
  }, []);

  useEffect(() => {
    if (search.trim().length < 1) {
      setResults([]);
      return;
    }
    const handle = setTimeout(() => {
      searchCompanies(search)
        .then(setResults)
        .catch(() => setResults([]));
    }, 350);
    return () => clearTimeout(handle);
  }, [search]);

  useEffect(() => {
    if (!symbols.length) return undefined;
    const stream = createPriceStream(symbols);
    stream.addEventListener("prices", (event) => {
      const updates = JSON.parse(event.data);
      setPrices((prev) => {
        const next = { ...prev };
        updates.forEach((item) => {
          next[item.symbol] = item.price;
        });
        return next;
      });
    });
    return () => stream.close();
  }, [symbols]);

  const addCompany = async (company) => {
    try {
      const created = await addWatchlistItem({
        symbol: company.symbol,
        company_name: company.name,
      });
      setWatchlist((prev) => [...prev, created]);
    } catch (requestError) {
      setError(requestError.response?.data?.detail || "Cannot add symbol");
    }
  };

  const removeCompany = async (symbol) => {
    await removeWatchlistItem(symbol);
    setWatchlist((prev) => prev.filter((item) => item.symbol !== symbol));
  };

  const signOut = async () => {
    await logout();
    onLogout();
  };

  return (
    <main className="dashboard">
      <header className="dashboard-header">
        <div>
          <h1>Watchlist Dashboard</h1>
          <p>{user.email}</p>
        </div>
        <button onClick={signOut}>Logout</button>
      </header>

      <section className="card">
        <h2>Search companies</h2>
        <input
          placeholder="Search by symbol or name"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
        />
        <div className="list">
          {results.map((company) => {
            const exists = watchlist.some((item) => item.symbol === company.symbol);
            return (
              <div key={company.symbol} className="list-item">
                <span>
                  {company.symbol} - {company.name}
                </span>
                <button disabled={exists} onClick={() => addCompany(company)}>
                  {exists ? "Added" : "Add"}
                </button>
              </div>
            );
          })}
        </div>
      </section>

      <section className="card">
        <h2>My watchlist</h2>
        <div className="list">
          {watchlist.map((item) => (
            <div key={item.symbol} className="list-item">
              <span>
                {item.symbol} - {item.company_name}{" "}
                {prices[item.symbol] ? <strong>(${prices[item.symbol]})</strong> : null}
              </span>
              <div className="actions">
                <Link to={`/chart/${item.symbol}`}>
                  Show chart
                </Link>
                <button onClick={() => removeCompany(item.symbol)}>Remove</button>
              </div>
            </div>
          ))}
          {!watchlist.length && <p>No companies in your watchlist yet.</p>}
        </div>
      </section>

      {error && <p className="error">{error}</p>}
    </main>
  );
}
