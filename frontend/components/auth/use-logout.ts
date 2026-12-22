"use client";

import { useState } from "react";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { logout } from "@/lib/auth";

export function useLogout() {
  const showToast = useToast();
  const [isLoggingOut, setIsLoggingOut] = useState(false);

  async function handleLogout() {
    setIsLoggingOut(true);
    try {
      await logout();
    } catch (error) {
      showToast(errorMessage(error), "error");
      setIsLoggingOut(false);
    }
  }

  return { isLoggingOut, handleLogout };
}
