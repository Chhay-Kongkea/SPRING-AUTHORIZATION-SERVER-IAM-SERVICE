import * as AlertDialogPrimitive from "@radix-ui/react-alert-dialog";
import type { ComponentPropsWithoutRef } from "react";
import { cn } from "../../lib/utils";

export const AlertDialog = AlertDialogPrimitive.Root;
export const AlertDialogTrigger = AlertDialogPrimitive.Trigger;
export const AlertDialogCancel = AlertDialogPrimitive.Cancel;
export const AlertDialogAction = AlertDialogPrimitive.Action;

export function AlertDialogContent({
                                     className,
                                     ...props
                                   }: ComponentPropsWithoutRef<typeof AlertDialogPrimitive.Content>) {
  return (
      <AlertDialogPrimitive.Portal>
        <AlertDialogPrimitive.Overlay className="fixed inset-0 bg-black/50" />
        <AlertDialogPrimitive.Content
            className={cn(
                "fixed left-1/2 top-1/2 w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 rounded-lg border bg-background p-6 shadow-lg",
                className
            )}
            {...props}
        />
      </AlertDialogPrimitive.Portal>
  );
}

export const AlertDialogHeader = ({
                                    className,
                                    ...props
                                  }: ComponentPropsWithoutRef<"div">) => (
    <div className={cn("space-y-2", className)} {...props} />
);

export const AlertDialogFooter = ({
                                    className,
                                    ...props
                                  }: ComponentPropsWithoutRef<"div">) => (
    <div className={cn("mt-6 flex justify-end gap-2", className)} {...props} />
);

export const AlertDialogTitle = AlertDialogPrimitive.Title;
export const AlertDialogDescription = AlertDialogPrimitive.Description;