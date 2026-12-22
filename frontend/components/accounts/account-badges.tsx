import { Badge } from "@/components/ui/badge";
import { getRoles, ROLES } from "@/lib/roles";

const ROLE_TONES = ["warning", "info", "neutral"] as const;

export function StatusBadge({ isActive }: { isActive: boolean }) {
  return <Badge tone={isActive ? "success" : "danger"}>{isActive ? "Đang hoạt động" : "Đã khóa"}</Badge>;
}

export function RoleBadges({ roleCode }: { roleCode: string }) {
  const roles = getRoles(roleCode);
  if (roles.length === 0) return <span className="text-sm text-zinc-600">Chưa có vai trò</span>;
  return (
    <span className="flex flex-wrap gap-1">
      {roles.map((index) => (
        <Badge key={index} tone={ROLE_TONES[index]}>
          {ROLES[index].label}
        </Badge>
      ))}
    </span>
  );
}
