import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { iamApi } from "../../api";
import type { SystemSetting } from "../../types";
import { extractApiError } from "./errorUtils";

export function SettingsPage() {
  const queryClient = useQueryClient();
  const query = useQuery({ queryKey: ["system-settings"], queryFn: iamApi.systemSettings });
  const [drafts, setDrafts] = useState<Record<string, string>>({});

  const update = useMutation({
    mutationFn: ({ key, value }: { key: string; value: string }) => iamApi.updateSystemSetting(key, value),
    onSuccess: (updated) => {
      toast.success(`Updated ${updated.label}`);
      setDrafts((prev) => {
        const next = { ...prev };
        delete next[updated.key];
        return next;
      });
      void queryClient.invalidateQueries({ queryKey: ["system-settings"] });
      void queryClient.invalidateQueries({ queryKey: ["audit-logs"] });
    },
    onError: (err) => toast.error(extractApiError(err, "Unable to update setting"))
  });

  const grouped = (query.data ?? []).reduce<Record<string, SystemSetting[]>>((acc, item) => {
    (acc[item.category] ??= []).push(item);
    return acc;
  }, {});

  return (
    <div className="stack">
      <div className="card stack">
        <div>
          <h1>System Configuration</h1>
          <p className="muted">
            Manage validated application-level IAM settings. Infrastructure secrets, database credentials, and environment variables are intentionally excluded.
          </p>
        </div>
        <div className="notice">
          Every configuration update is validated server-side and recorded in the immutable audit log.
        </div>

        {query.isLoading && <p className="muted">Loading settings…</p>}
        {query.isError && <div className="notice error">{extractApiError(query.error, "Unable to load settings")}</div>}

        {Object.entries(grouped).map(([category, items]) => (
          <div className="subcard stack" key={category}>
            <h2 style={{ textTransform: "capitalize" }}>{category}</h2>
            {items.map((setting) => {
              const currentDraft = drafts[setting.key] ?? setting.value;
              const dirty = currentDraft !== setting.value;
              return (
                <div className="row" key={setting.key} style={{ borderTop: "1px solid var(--border)", paddingTop: 12 }}>
                  <div style={{ flex: "1 1 280px" }}>
                    <div><strong>{setting.label}</strong> <span className="mono muted">({setting.key})</span></div>
                    <div className="muted">{setting.description}</div>
                    <div className="muted" style={{ fontSize: 12 }}>
                      Default: <span className="mono">{setting.defaultValue}</span> · Updated {new Date(setting.updatedAt).toLocaleString()} by {setting.updatedBy}
                    </div>
                  </div>
                  <div className="actions">
                    {setting.valueType === "BOOLEAN" ? (
                      <select
                        className="input"
                        style={{ width: 130, marginTop: 0 }}
                        aria-label={setting.label}
                        value={currentDraft}
                        onChange={(e) => setDrafts((prev) => ({ ...prev, [setting.key]: e.target.value }))}
                      >
                        <option value="true">Enabled</option>
                        <option value="false">Disabled</option>
                      </select>
                    ) : setting.valueType === "LOCALE" ? (
                      <select
                        className="input"
                        style={{ width: 130, marginTop: 0 }}
                        aria-label={setting.label}
                        value={currentDraft}
                        onChange={(e) => setDrafts((prev) => ({ ...prev, [setting.key]: e.target.value }))}
                      >
                        <option value="en">English (en)</option>
                        <option value="km">Khmer (km)</option>
                      </select>
                    ) : (
                      <input
                        className="input"
                        style={{ width: 220, marginTop: 0 }}
                        type={setting.valueType === "INTEGER" ? "number" : setting.valueType === "EMAIL" ? "email" : "text"}
                        aria-label={setting.label}
                        value={currentDraft}
                        onChange={(e) => setDrafts((prev) => ({ ...prev, [setting.key]: e.target.value }))}
                      />
                    )}
                    <button
                      className="button sm"
                      type="button"
                      disabled={!dirty || update.isPending}
                      onClick={() => {
                        if (window.confirm(`Update "${setting.label}" to "${currentDraft}"?`)) {
                          update.mutate({ key: setting.key, value: currentDraft });
                        }
                      }}
                    >
                      Save
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        ))}
      </div>
    </div>
  );
}
