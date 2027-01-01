import type { CurrentUser } from "@/types/auth";

export type Session =
  | { status: "loading"; user: null }
  | { status: "authenticated"; user: CurrentUser }
  | { status: "anonymous"; user: null }
  | { status: "error"; user: null };

const LOADING: Session = { status: "loading", user: null };

let session: Session = LOADING;
let accessToken: string | null = null;
const listeners = new Set<() => void>();

function publish(next: Session) {
  session = next;
  listeners.forEach((listener) => listener());
}

export function decodeUser(token: string): CurrentUser {
  const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
  const bytes = Uint8Array.from(atob(payload), (char) => char.charCodeAt(0));
  const claims = JSON.parse(new TextDecoder().decode(bytes)) as Partial<Record<string, unknown>>;
  return {
    id: String(claims.id ?? ""),
    name: String(claims.name ?? claims.phone ?? ""),
    phone: String(claims.phone ?? ""),
    isAdmin: claims.isAdmin === true,
  };
}

export function getAccessToken() {
  return accessToken;
}

export function setAccessToken(token: string) {
  const user = decodeUser(token);
  accessToken = token;
  publish({ status: "authenticated", user });
}

export function clearSession() {
  accessToken = null;
  publish({ status: "anonymous", user: null });
}

export function setSessionStatus(status: "loading" | "error") {
  publish({ status, user: null });
}

export function getSession() {
  return session;
}

export function getServerSession() {
  return LOADING;
}

export function subscribeSession(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}
