import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "",
  withCredentials: true,
});

export async function register(payload) {
  const { data } = await api.post("/api/v1/auth/register", payload);
  return data;
}

export async function login(payload) {
  const { data } = await api.post("/api/v1/auth/login", payload);
  return data;
}

export async function me() {
  const { data } = await api.get("/api/v1/auth/me");
  return data;
}

export async function logout() {
  await api.post("/api/v1/auth/logout");
}

export async function getWatchlist() {
  const { data } = await api.get("/api/v1/watchlists/me");
  return {
    items: (data.items || []).map((item) => ({
      symbol: item.symbol,
      company_name: item.companyName ?? item.company_name,
      added_at: item.addedAt ?? item.added_at,
    })),
  };
}

export async function addWatchlistItem(payload) {
  const requestPayload = {
    symbol: payload.symbol,
    companyName: payload.companyName ?? payload.company_name,
  };
  const { data } = await api.post("/api/v1/watchlists/me/items", requestPayload);
  return {
    symbol: data.symbol,
    company_name: data.companyName ?? data.company_name,
    added_at: data.addedAt ?? data.added_at,
  };
}

export async function removeWatchlistItem(symbol) {
  await api.delete(`/api/v1/watchlists/me/items/${symbol}`);
}

export async function searchCompanies(query) {
  const { data } = await api.get("/api/v1/companies/search", { params: { q: query } });
  return data;
}

export async function getChart(symbol, range = "1D", interval = "1m") {
  const { data } = await api.get(`/api/v1/markets/charts/${symbol}`, {
    params: { range, interval },
  });
  return data;
}

export function createPriceStream(symbols) {
  const base = import.meta.env.VITE_API_BASE_URL || window.location.origin;
  const url = new URL("/api/v1/stream/prices", base);
  url.searchParams.set("symbols", symbols.join(","));
  return new EventSource(url.toString(), { withCredentials: true });
}
