"use client";

import { Store } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { HeaderLink } from "@/components/layout/app-shell";
import { hasRole, ROLE_MANAGE } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function ManageLink({ shopId }: { shopId: string }) {
  const { user } = useSession();
  const { data: shops } = useQuery(`shops:${user?.id}`, getShops);
  const canManage = shops?.some((shop) => shop.id === shopId && hasRole(shop.role_code, ROLE_MANAGE));

  if (!canManage) return null;
  return <HeaderLink href={`/shops/${shopId}/products`} label="Quản lý" icon={Store} />;
}
