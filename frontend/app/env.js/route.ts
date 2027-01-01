import { connection } from "next/server";

export async function GET() {
  await connection();
  const env = process.env;
  const apiUrl = env.NEXT_PUBLIC_API_URL || "http://localhost:3000";
  return new Response(`window.__API_URL__=${JSON.stringify(apiUrl)};`, {
    headers: {
      "Content-Type": "application/javascript; charset=utf-8",
      "Cache-Control": "no-store",
    },
  });
}
