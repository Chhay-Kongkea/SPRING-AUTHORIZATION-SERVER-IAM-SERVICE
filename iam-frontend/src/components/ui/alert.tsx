import type { HTMLAttributes } from "react";
import { cn } from "../../lib/utils";

export function Alert({
                        className,
                        variant = "default",
                        ...props
                      }: HTMLAttributes<HTMLDivElement> & {
  variant?: "default" | "destructive";
}) {
  return (
      <div
          role="alert"
          className={cn(
              "rounded-lg border p-4 text-sm",
              variant === "destructive"
                  ? "border-red-200 bg-red-50 text-red-800"
                  : "",
              className
          )}
          {...props}
      />
  );
}

export function AlertTitle({
                             className,
                             ...props
                           }: HTMLAttributes<HTMLHeadingElement>) {
  return (
      <h5 className={cn("mb-1 font-semibold", className)} {...props} />
  );
}

export function AlertDescription({
                                   className,
                                   ...props
                                 }: HTMLAttributes<HTMLParagraphElement>) {
  return (
      <p className={cn("text-sm text-muted-foreground", className)} {...props} />
  );
}