import type { HTMLAttributes, ReactNode } from "react";

import { cn } from "@/lib/cn";

type EyebrowProps = HTMLAttributes<HTMLParagraphElement> & {
  children: ReactNode;
};

export function Eyebrow({ className, children, ...props }: EyebrowProps) {
  return (
    <p
      className={cn(
        "mb-[var(--spacing-8)] text-xs font-bold tracking-wider text-accent uppercase select-none",
        className,
      )}
      {...props}
    >
      {children}
    </p>
  );
}
