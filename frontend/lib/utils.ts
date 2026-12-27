export function cn(...classes: (string | false | null | undefined)[]): string {
  return classes.filter(Boolean).join(" ");
}

const DATE_TIME_FORMAT = new Intl.DateTimeFormat("vi-VN", {
  timeZone: "Asia/Ho_Chi_Minh",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
});

const DATE_TIME_INPUT_FORMAT = new Intl.DateTimeFormat("sv-SE", {
  timeZone: "Asia/Ho_Chi_Minh",
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
  hour: "2-digit",
  minute: "2-digit",
});

const NUMBER_FORMAT = new Intl.NumberFormat("vi-VN");

export function formatNumber(value: number): string {
  return NUMBER_FORMAT.format(value);
}

export function formatDateTime(value: string): string {
  return DATE_TIME_FORMAT.format(new Date(value));
}

export function toDateTimeInput(value: string | Date): string {
  return DATE_TIME_INPUT_FORMAT.format(new Date(value)).replace(" ", "T").padStart(16, "0");
}

export function fromDateTimeInput(value: string): string {
  const input = value.slice(0, 16);
  const time = Date.parse(`${input}:00+07:00`);
  const difference = Date.parse(`${toDateTimeInput(new Date(time))}:00Z`) - Date.parse(`${input}:00Z`);
  return new Date(time - difference).toISOString();
}
