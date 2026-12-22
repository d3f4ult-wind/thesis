"use client";

import { ROLES } from "@/lib/roles";
import { cn } from "@/lib/utils";

interface RolePickerProps {
  value: number[];
  error?: string;
  disabled?: boolean;
  onChange: (roles: number[]) => void;
}

export function RolePicker({ value, error, disabled = false, onChange }: RolePickerProps) {
  return (
    <fieldset disabled={disabled} className="space-y-1.5">
      <legend className="text-sm font-medium">Vai trò</legend>
      <div className="space-y-2">
        {ROLES.map((role) => {
          const isChecked = value.includes(role.index);
          return (
            <label
              key={role.index}
              className={cn(
                "flex items-start gap-3 rounded-lg border p-3",
                isChecked ? "border-yellow-500 bg-yellow-50" : "border-zinc-200",
                disabled ? "cursor-not-allowed opacity-70" : "cursor-pointer hover:border-zinc-300",
              )}
            >
              <input
                type="checkbox"
                checked={isChecked}
                onChange={() =>
                  onChange(isChecked ? value.filter((index) => index !== role.index) : [...value, role.index])
                }
                className="mt-0.5 size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
              />
              <span>
                <span className="block text-sm font-medium">{role.label}</span>
                <span className="block text-sm text-zinc-600">{role.description}</span>
              </span>
            </label>
          );
        })}
      </div>
      {error && (
        <p role="alert" className="text-sm text-rose-700">
          {error}
        </p>
      )}
    </fieldset>
  );
}
